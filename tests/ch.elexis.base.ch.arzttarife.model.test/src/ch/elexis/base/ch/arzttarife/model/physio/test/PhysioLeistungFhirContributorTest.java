package ch.elexis.base.ch.arzttarife.model.physio.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

import org.hl7.fhir.r4.model.ChargeItemDefinition;
import org.hl7.fhir.r4.model.ChargeItemDefinition.ChargeItemDefinitionPriceComponentType;
import org.hl7.fhir.r4.model.ChargeItemDefinition.ChargeItemDefinitionPropertyGroupComponent;
import org.hl7.fhir.r4.model.ChargeItemDefinition.ChargeItemDefinitionPropertyGroupPriceComponentComponent;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.StringType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import ch.elexis.base.ch.arzttarife.model.service.ArzttarifeModelServiceHolder;
import ch.elexis.base.ch.arzttarife.physio.IPhysioLeistung;
import ch.elexis.core.jpa.entities.PhysioLeistung;
import ch.elexis.core.cdi.PortableServiceLoader;
import ch.elexis.core.findings.util.fhir.ICodeElementFhirContributor;
import ch.elexis.core.findings.util.fhir.IFhirTransformer;
import ch.elexis.core.findings.util.fhir.IFhirTransformerRegistry;
import ch.elexis.core.model.IBillingSystemFactor;
import ch.elexis.core.model.ICodeElement;
import ch.elexis.core.model.Identifiable;
import ch.elexis.core.services.IModelService;
import ch.elexis.core.services.holder.BillingServiceHolder;

/**
 * Tests the {@link ICodeElementFhirContributor} of the Physiotherapie code
 * system through the {@link IFhirTransformer} for
 * {@link ChargeItemDefinition}/{@link ICodeElement}. The contributor is
 * registered as OSGi component in ch.elexis.base.ch.arzttarife.model. The
 * BASE price component is expected to be TP x billing system factor.
 */
public class PhysioLeistungFhirContributorTest {

	private static final String ZIFFER = "99990";
	private static final String TEXT = "Test Physio Position";
	private static final String TP = "100";
	private static final String LAW = "KVG";
	private static final LocalDate VALID_FROM = LocalDate.of(2027, 1, 1);

	private IFhirTransformer<ChargeItemDefinition, ICodeElement> transformer;
	private IModelService modelService;
	private IPhysioLeistung leistung;

	@Before
	public void before() {
		transformer = PortableServiceLoader.get(IFhirTransformerRegistry.class)
				.getTransformerFor(ChargeItemDefinition.class, ICodeElement.class);
		assertNotNull(transformer);

		modelService = ArzttarifeModelServiceHolder.get();
		leistung = modelService.create(IPhysioLeistung.class);
		leistung.setZiffer(ZIFFER);
		leistung.setText(TEXT);
		leistung.setTP(TP);
		leistung.setValidFrom(VALID_FROM);
		modelService.setEntityProperty("law", LAW, leistung);
		modelService.save(leistung);
		leistung = modelService.load(leistung.getId(), IPhysioLeistung.class).orElseThrow();
		assertEquals(PhysioLeistung.CODESYSTEM_NAME, leistung.getCodeSystemName());
	}

	@After
	public void after() {
		if (leistung != null) {
			modelService.remove(leistung);
			leistung = null;
		}
	}

	@Test
	public void testGetFhirObject() {
		Optional<ChargeItemDefinition> result = transformer.getFhirObject(leistung);
		assertTrue(result.isPresent());
		ChargeItemDefinition definition = result.get();

		// id is the Elexis id, system and code are separate
		assertEquals(leistung.getId(), definition.getIdElement().getIdPart());
		assertEquals("ChargeItemDefinition", definition.getIdElement().getResourceType());
		assertEquals("http://elexis.info/fhir/ChargeItemDefinition/service/physiotherapie/" + ZIFFER,
				definition.getUrl());

		Coding coding = definition.getCode().getCoding().get(0);
		assertEquals("http://elexis.info/codeelement/service/physiotherapie", coding.getSystem());
		assertEquals(ZIFFER, coding.getCode());

		// effectivePeriod from the validity of the leistung
		assertTrue(definition.hasEffectivePeriod());
		assertEquals(VALID_FROM, toLocalDate(definition.getEffectivePeriod().getStart()));

		// law extension
		assertEquals(LAW, getExtensionValue(definition, ICodeElementFhirContributor.EXTENSION_LAW_URL));

		// BASE price component is TP x billing system factor
		Optional<IBillingSystemFactor> systemFactor = BillingServiceHolder.get()
				.getBillingSystemFactor(PhysioLeistung.CODESYSTEM_NAME, LocalDate.now());
		if (systemFactor.isPresent()) {
			assertEquals(1, definition.getPropertyGroup().size());
			ChargeItemDefinitionPropertyGroupComponent group = definition.getPropertyGroup().get(0);
			assertEquals(1, group.getPriceComponent().size());
			ChargeItemDefinitionPropertyGroupPriceComponentComponent priceComponent = group.getPriceComponent()
					.get(0);
			assertEquals(ChargeItemDefinitionPriceComponentType.BASE, priceComponent.getType());
			double expected = Double.parseDouble(TP) * systemFactor.get().getFactor();
			assertEquals(0, BigDecimal.valueOf(expected).compareTo(priceComponent.getAmount().getValue()));
			assertEquals("CHF", priceComponent.getAmount().getCurrency());
		} else {
			assertTrue(definition.getPropertyGroup().stream().allMatch(g -> g.getPriceComponent().isEmpty()));
		}

		// system specific property extensions
		assertEquals(ZIFFER, getExtensionValue(definition, ICodeElementFhirContributor.EXTENSION_PROPERTY_URL + "/ziffer"));
		assertEquals(TP, getExtensionValue(definition, ICodeElementFhirContributor.EXTENSION_PROPERTY_URL + "/tp"));
	}

	@Test
	public void testGetLocalObjectByCode() {
		ChargeItemDefinition definition = transformer.getFhirObject(leistung).orElseThrow();

		Optional<ICodeElement> result = transformer.getLocalObject(definition);
		assertTrue(result.isPresent());
		assertEquals(ZIFFER, result.get().getCode());
		assertEquals(PhysioLeistung.CODESYSTEM_NAME, result.get().getCodeSystemName());
	}

	@Test
	public void testGetLocalObjectForReference() {
		Optional<? extends Identifiable> result = transformer
				.getLocalObjectForReference("ChargeItemDefinition/" + leistung.getId());
		assertTrue(result.isPresent());
		assertEquals(leistung.getId(), result.get().getId());

		assertTrue(transformer.getLocalObjectForReference("ChargeItemDefinition/unknown-id").isEmpty());
	}

	private static String getExtensionValue(ChargeItemDefinition definition, String url) {
		for (Extension extension : definition.getExtension()) {
			if (url.equals(extension.getUrl()) && extension.getValue() instanceof StringType) {
				return ((StringType) extension.getValue()).getValue();
			}
		}
		return null;
	}

	private static LocalDate toLocalDate(Date date) {
		return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	}
}