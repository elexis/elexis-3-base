package ch.elexis.base.ch.arzttarife.model.tardoc.test;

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
import org.junit.Before;
import org.junit.Test;

import ch.elexis.base.ch.arzttarife.tardoc.ITardocLeistung;
import ch.elexis.base.ch.arzttarife.tardoc.model.TardocConstants;
import ch.elexis.base.ch.arzttarife.tardoc.model.TardocLeistung;
import ch.elexis.core.cdi.PortableServiceLoader;
import ch.elexis.core.findings.util.fhir.ICodeElementFhirContributor;
import ch.elexis.core.findings.util.fhir.IFhirTransformer;
import ch.elexis.core.findings.util.fhir.IFhirTransformerRegistry;
import ch.elexis.core.model.ICodeElement;
import ch.elexis.core.model.Identifiable;

/**
 * Tests the {@link ICodeElementFhirContributor} of the TARDOC code system
 * through the {@link IFhirTransformer} for
 * {@link ChargeItemDefinition}/{@link ICodeElement}. The contributor is
 * registered as OSGi component in ch.elexis.base.ch.arzttarife.model.
 */
public class TardocLeistungFhirContributorTest {

	private static final String CODE = "AA.00.0010";
	private static final LocalDate VALID_AT = LocalDate.of(2026, 1, 1);

	private IFhirTransformer<ChargeItemDefinition, ICodeElement> transformer;
	private ITardocLeistung leistung;

	@Before
	public void before() {
		transformer = PortableServiceLoader.get(IFhirTransformerRegistry.class)
				.getTransformerFor(ChargeItemDefinition.class, ICodeElement.class);
		assertNotNull(transformer);

		leistung = TardocLeistung.getFromCode(CODE, VALID_AT, null);
		assertNotNull(leistung);
		assertEquals(TardocConstants.TardocLeistung.CODESYSTEM_NAME, leistung.getCodeSystemName());
	}

	@Test
	public void testGetFhirObject() {
		Optional<ChargeItemDefinition> result = transformer.getFhirObject(leistung);
		assertTrue(result.isPresent());
		ChargeItemDefinition definition = result.get();

		// id is the Elexis id (code-validFrom[-law]), system and code are separate
		assertEquals(leistung.getId(), definition.getIdElement().getIdPart());
		assertEquals("ChargeItemDefinition", definition.getIdElement().getResourceType());
		assertEquals("http://elexis.info/fhir/ChargeItemDefinition/service/tardoc/" + CODE, definition.getUrl());

		Coding coding = definition.getCode().getCoding().get(0);
		assertEquals("http://elexis.info/codeelement/service/tardoc", coding.getSystem());
		assertEquals(CODE, coding.getCode());

		// effectivePeriod from the validity of the leistung
		assertTrue(definition.hasEffectivePeriod());
		assertEquals(leistung.getValidFrom(), toLocalDate(definition.getEffectivePeriod().getStart()));
		assertEquals(leistung.getValidTo(), toLocalDate(definition.getEffectivePeriod().getEnd()));

		// law extension, if the leistung is bound to a law
		String lawExtension = getExtensionValue(definition, ICodeElementFhirContributor.EXTENSION_LAW_URL);
		if (leistung.getLaw() != null && !leistung.getLaw().isBlank()) {
			assertEquals(leistung.getLaw(), lawExtension);
		} else {
			assertTrue(lawExtension == null);
		}

		// derived from the parent chapter
		if (leistung.getParent() != null && leistung.getParent().getId() != null) {
			assertTrue(definition.getDerivedFromUri().stream().map(u -> u.getValue())
					.anyMatch(u -> u.equals("ChargeItemDefinition/" + leistung.getParent().getId())));
		}

		// BASE price component is the factor adjusted getPrice()
		assertEquals(1, definition.getPropertyGroup().size());
		ChargeItemDefinitionPropertyGroupComponent group = definition.getPropertyGroup().get(0);
		assertEquals(1, group.getPriceComponent().size());
		ChargeItemDefinitionPropertyGroupPriceComponentComponent priceComponent = group.getPriceComponent().get(0);
		assertEquals(ChargeItemDefinitionPriceComponentType.BASE, priceComponent.getType());
		assertEquals(0, BigDecimal.valueOf(leistung.getPrice().getAmount())
				.compareTo(priceComponent.getAmount().getValue()));
		assertEquals("CHF", priceComponent.getAmount().getCurrency());

		// system specific property extensions
		assertEquals(leistung.getServiceTyp(), getExtensionValue(definition,
				ICodeElementFhirContributor.EXTENSION_PROPERTY_URL + "/serviceTyp"));
		assertEquals(leistung.getSparte(), getExtensionValue(definition,
				ICodeElementFhirContributor.EXTENSION_PROPERTY_URL + "/sparte"));
		assertEquals(Integer.toString(leistung.getAL()), getExtensionValue(definition,
				ICodeElementFhirContributor.EXTENSION_PROPERTY_URL + "/al"));
		assertEquals(Integer.toString(leistung.getIPL()), getExtensionValue(definition,
				ICodeElementFhirContributor.EXTENSION_PROPERTY_URL + "/ipl"));
	}

	@Test
	public void testGetLocalObjectByCode() {
		ChargeItemDefinition definition = transformer.getFhirObject(leistung).orElseThrow();

		Optional<ICodeElement> result = transformer.getLocalObject(definition);
		assertTrue(result.isPresent());
		assertEquals(CODE, result.get().getCode());
		assertEquals(TardocConstants.TardocLeistung.CODESYSTEM_NAME, result.get().getCodeSystemName());
	}

	@Test
	public void testGetLocalObjectForReference() {
		// the id based lookup is authoritative, as the id encodes validFrom and law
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