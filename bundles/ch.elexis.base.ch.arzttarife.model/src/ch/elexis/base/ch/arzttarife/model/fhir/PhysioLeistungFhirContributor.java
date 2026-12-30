package ch.elexis.base.ch.arzttarife.model.fhir;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.hl7.fhir.r4.model.ChargeItemDefinition;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.StringType;
import org.osgi.service.component.annotations.Component;

import ch.elexis.base.ch.arzttarife.model.service.ArzttarifeModelServiceHolder;
import ch.elexis.base.ch.arzttarife.physio.IPhysioLeistung;
import ch.elexis.core.findings.util.fhir.ICodeElementFhirContributor;
import ch.elexis.core.model.IBillingSystemFactor;
import ch.elexis.core.model.ICodeElement;
import ch.elexis.core.services.holder.BillingServiceHolder;
import ch.rgw.tools.Money;
import jakarta.enterprise.context.Dependent;

/**
 * Contributes Physiotherapie specific fields to the {@link ChargeItemDefinition}
 * of an {@link IPhysioLeistung}. The BASE price component is the tax points
 * ({@link IPhysioLeistung#getTP()}) multiplied with the billing system factor
 * (TP x factor), as {@link IPhysioLeistung} has no {@code Money} price on the
 * model. If TP is not numeric or no factor is available, no price component is
 * added and the TP is carried as property extension only.
 */
@Dependent
@Component
public class PhysioLeistungFhirContributor implements ICodeElementFhirContributor {

	@Override
	public String getCodeSystemName() {
		return ch.elexis.core.jpa.entities.PhysioLeistung.CODESYSTEM_NAME;
	}

	@Override
	public void contributeToChargeItemDefinition(ChargeItemDefinition definition, ICodeElement element) {
		if (!(element instanceof IPhysioLeistung leistung)) {
			return;
		}

		Period effectivePeriod = new Period();
		if (leistung.getValidFrom() != null) {
			effectivePeriod.setStart(toDate(leistung.getValidFrom()));
		}
		if (leistung.getValidTo() != null) {
			effectivePeriod.setEnd(toDate(leistung.getValidTo()));
		}
		definition.setEffectivePeriod(effectivePeriod);

		if (StringUtils.isNotBlank(leistung.getLaw())) {
			definition.addExtension(EXTENSION_LAW_URL, new StringType(leistung.getLaw()));
		}

		// BASE price is TP x billing system factor
		Money price = getPrice(leistung);
		if (price != null) {
			ICodeElementFhirContributor.addBasePriceComponent(definition, price);
		}

		addProperty(definition, "ziffer", leistung.getZiffer());
		addProperty(definition, "tp", leistung.getTP());
		addProperty(definition, "kapitel", leistung.getKapitel());
		addProperty(definition, "description", leistung.getDescription());
		addProperty(definition, "interpretation", leistung.getInterpretation());
	}

	@Override
	public Optional<ICodeElement> loadById(String id) {
		if (StringUtils.isBlank(id)) {
			return Optional.empty();
		}
		return ArzttarifeModelServiceHolder.get().load(id, IPhysioLeistung.class).map(ICodeElement.class::cast);
	}

	private static Money getPrice(IPhysioLeistung leistung) {
		if (leistung.getTP() != null && NumberUtils.isCreatable(leistung.getTP())) {
			double tp = NumberUtils.toDouble(leistung.getTP());
			Optional<IBillingSystemFactor> systemFactor = BillingServiceHolder.get()
					.getBillingSystemFactor(leistung.getCodeSystemName(), LocalDate.now());
			if (systemFactor.isPresent()) {
				return new Money(tp * systemFactor.get().getFactor());
			}
		}
		return null;
	}

	private static void addProperty(ChargeItemDefinition definition, String key, String value) {
		if (StringUtils.isNotBlank(value)) {
			definition.addExtension(EXTENSION_PROPERTY_URL + "/" + key, new StringType(value));
		}
	}

	private static Date toDate(LocalDate date) {
		return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
	}
}
