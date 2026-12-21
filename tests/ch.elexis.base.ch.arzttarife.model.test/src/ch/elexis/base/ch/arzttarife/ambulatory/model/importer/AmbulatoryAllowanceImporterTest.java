package ch.elexis.base.ch.arzttarife.ambulatory.model.importer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.FileNotFoundException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Status;
import org.junit.Test;

import ch.elexis.base.ch.arzttarife.ambulatory.IAmbulatoryAllowance;
import ch.elexis.core.model.ICodeElement;
import ch.elexis.core.rcp.utils.OsgiServiceUtil;
import ch.elexis.core.services.ICodeElementService;
import ch.elexis.core.services.ICodeElementService.ContextKeys;

public class AmbulatoryAllowanceImporterTest {

	@Test
	public void performImport() throws FileNotFoundException, SQLException {
		AmbulatoryAllowanceReferenceDataImporter importer = new AmbulatoryAllowanceReferenceDataImporter();
		Status retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				AmbulatoryAllowanceImporterTest.class.getResourceAsStream(
						"/rsc/250808_Anhang_A1_Katalog_der_Ambulanten_Pauschalen_CSV_v1.1c.csv"),
				null);
		assertEquals(IStatus.OK, retStatus.getCode());

		ICodeElementService codeElementService = OsgiServiceUtil.getService(ICodeElementService.class).get();

		ICodeElement element = codeElementService.loadFromString("Ambulantepauschalen", "C01.50C", null).get();
		assertNotNull(element);
		assertNotNull(element.getText());
		assertTrue(element.getText().startsWith("Lumbalpunktion"));
		assertFalse(element.getText().contains("\n"));
		assertEquals(LocalDate.of(2026, 1, 1), ((IAmbulatoryAllowance) element).getValidFrom());
		OsgiServiceUtil.ungetService(codeElementService);
	}
	@Test
	public void performUpdate() {
		AmbulatoryAllowanceReferenceDataImporter importer = new AmbulatoryAllowanceReferenceDataImporter();
		Status retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				AmbulatoryAllowanceImporterTest.class.getResourceAsStream(
						"/rsc/250808_Anhang_A1_Katalog_der_Ambulanten_Pauschalen_CSV_v1.1c.csv"),
				null);
		assertEquals(IStatus.OK, retStatus.getCode());

		importer = new AmbulatoryAllowanceReferenceDataImporter();
		retStatus = (Status) importer.performImport(new NullProgressMonitor(), AmbulatoryAllowanceImporterTest.class
				.getResourceAsStream("/rsc/Ambulante_Pauschalen_v1.2_261125.csv"), null);
		assertEquals(IStatus.OK, retStatus.getCode());

		LocalDate date11 = LocalDate.of(2026, 1, 1);
		LocalDate date12 = LocalDate.of(2027, 1, 1);

		ICodeElementService codeElementService = OsgiServiceUtil.getService(ICodeElementService.class).get();

		ICodeElement element11 = codeElementService
				.loadFromString("Ambulantepauschalen", "C01.50C", Map.of(ContextKeys.DATE, date11)).get();
		assertNotNull(element11);
		assertNotNull(element11.getText());
		assertTrue(element11.getText().startsWith("Lumbalpunktion"));
		assertFalse(element11.getText().contains("\n"));
		assertEquals(LocalDate.of(2026, 1, 1), ((IAmbulatoryAllowance) element11).getValidFrom());

		ICodeElement element12 = codeElementService
				.loadFromString("Ambulantepauschalen", "C01.50C", Map.of(ContextKeys.DATE, date12)).get();
		assertNotNull(element12);
		assertNotNull(element12.getText());
		assertTrue(element12.getText().startsWith("Lumbal- oder Sub"));
		assertFalse(element12.getText().contains("\n"));
		assertEquals(LocalDate.of(2027, 1, 1), ((IAmbulatoryAllowance) element12).getValidFrom());
		assertEquals("94643", ((IAmbulatoryAllowance) element12).getTP());

		OsgiServiceUtil.ungetService(codeElementService);
	}

}
