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

public class AmbulatoryTarifImporterTest {

	@Test
	public void performImport() throws FileNotFoundException, SQLException {
		AmbulatoryTarifsReferenceDataImporter importer = new AmbulatoryTarifsReferenceDataImporter();
		Status retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				AmbulatoryTarifImporterTest.class.getResourceAsStream(
						"/rsc/250808_LKAAT_1.0c.CSV"),
				null);
		assertEquals(IStatus.OK, retStatus.getCode());

		ICodeElementService codeElementService = OsgiServiceUtil.getService(ICodeElementService.class).get();

		ICodeElement element = codeElementService.loadFromString("Ambulantetarife", "C06.CB.0010", null).get();
		assertNotNull(element);
		assertNotNull(element.getText());
		assertTrue(element.getText().startsWith("Laparoskopie"));
		assertFalse(element.getText().contains("\n"));
		assertEquals(LocalDate.of(2026, 1, 1), ((IAmbulatoryAllowance) element).getValidFrom());
		OsgiServiceUtil.ungetService(codeElementService);
	}
	@Test
	public void performUpdate() throws FileNotFoundException, SQLException {
		AmbulatoryTarifsReferenceDataImporter importer = new AmbulatoryTarifsReferenceDataImporter();
		Status retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				AmbulatoryTarifImporterTest.class.getResourceAsStream("/rsc/250808_LKAAT_1.0c.CSV"), null);
		assertEquals(IStatus.OK, retStatus.getCode());

		retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				AmbulatoryTarifImporterTest.class.getResourceAsStream("/rsc/LKAAT_Leistungskatalog_1.1_261125.csv"),
				null);
		assertEquals(IStatus.OK, retStatus.getCode());

		LocalDate date10 = LocalDate.of(2026, 1, 1);
		LocalDate date11 = LocalDate.of(2027, 1, 1);

		ICodeElementService codeElementService = OsgiServiceUtil.getService(ICodeElementService.class).get();

		ICodeElement element10 = codeElementService
				.loadFromString("Ambulantetarife", "C06.CB.0010", Map.of(ContextKeys.DATE, date10)).get();
		assertNotNull(element10);
		assertNotNull(element10.getText());
		assertTrue(element10.getText().startsWith("Laparoskopie"));
		assertFalse(element10.getText().contains("\n"));
		assertEquals(LocalDate.of(2026, 1, 1), ((IAmbulatoryAllowance) element10).getValidFrom());

		ICodeElement element11 = codeElementService
				.loadFromString("Ambulantetarife", "C06.CB.0010", Map.of(ContextKeys.DATE, date11)).get();
		assertNotNull(element11);
		assertNotNull(element11.getText());
		assertTrue(element11.getText().startsWith("Laparoskopie"));
		assertFalse(element11.getText().contains("\n"));
		assertEquals(LocalDate.of(2027, 1, 1), ((IAmbulatoryAllowance) element11).getValidFrom());

		OsgiServiceUtil.ungetService(codeElementService);
	}

}
