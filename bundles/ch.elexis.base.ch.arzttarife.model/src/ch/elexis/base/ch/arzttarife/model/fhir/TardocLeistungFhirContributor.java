package ch.elexis.base.ch.arzttarife.model.fhir;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.ChargeItemDefinition;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.StringType;
import org.osgi.service.component.annotations.Component;

import ch.elexis.base.ch.arzttarife.model.service.ArzttarifeModelServiceHolder;
import ch.elexis.base.ch.arzttarife.tardoc.ITardocLeistung;
import ch.elexis.base.ch.arzttarife.tardoc.model.TardocConstants;
import ch.elexis.core.findings.util.fhir.ICodeElementFhirContributor;
import ch.elexis.core.model.ICodeElement;
import ch.rgw.tools.Money;
import jakarta.enterprise.context.Dependent;

/**
 * Contributes Tardoc specific fields to the {@link ChargeItemDefinition} of an
 * {@link ITardocLeistung}. The BASE price component is the
 * {@link ITardocLeistung#getPrice() factor adjusted price}. Tardoc ids encode
 * code, validity date and law (e.g. {@code 00.01.0010-20240101-KVG}), therefore
 * {@link #loadById(String)} is the authoritative reverse lookup.
 */
@Dependent
@Component
public class TardocLeistungFhirContributor implements ICodeElementFhirContributor {

	@Override
	public String getCodeSystemName() {
		return TardocConstants.TardocLeistung.CODESYSTEM_NAME;
	}

	@Override
	public void contributeToChargeItemDefinition(ChargeItemDefinition definition, ICodeElement element) {
		if (!(element instanceof ITardocLeistung leistung)) {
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

		ITardocLeistung parent = leistung.getParent();
		if (parent != null && StringUtils.isNotBlank(parent.getId())) {
			definition.addDerivedFromUri("ChargeItemDefinition/" + parent.getId());
		}

		// BASE price is the billing system factor adjusted price
		Money price = leistung.getPrice();
		if (price != null) {
			ICodeElementFhirContributor.addBasePriceComponent(definition, price);
		}

		addProperty(definition, "serviceTyp", leistung.getServiceTyp());
		addProperty(definition, "sparte", leistung.getSparte());
		addProperty(definition, "nickname", leistung.getNickname());
		addProperty(definition, "al", Integer.toString(leistung.getAL()));
		addProperty(definition, "ipl", Integer.toString(leistung.getIPL()));
		addProperty(definition, "chapter", Boolean.toString(leistung.isChapter()));
		addProperty(definition, "zuschlagsleistung", Boolean.toString(leistung.isZuschlagsleistung()));
		addProperty(definition, "requiresSide", Boolean.toString(leistung.requiresSide()));
	}

	@Override
	public Optional<ICodeElement> loadById(String id) {
		if (StringUtils.isBlank(id)) {
			return Optional.empty();
		}
		return ArzttarifeModelServiceHolder.get().load(id, ITardocLeistung.class).map(ICodeElement.class::cast);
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
