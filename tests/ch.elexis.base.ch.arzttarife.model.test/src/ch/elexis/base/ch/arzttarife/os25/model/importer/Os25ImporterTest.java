package ch.elexis.base.ch.arzttarife.os25.model.importer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;

import java.io.FileNotFoundException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Status;
import org.junit.Test;

import ch.elexis.base.ch.arzttarife.os25.IOs25Leistung;
import ch.elexis.core.cdi.PortableServiceLoader;
import ch.elexis.core.model.ICodeElement;
import ch.elexis.core.services.ICodeElementService;
import ch.elexis.core.services.ICodeElementService.ContextKeys;

public class Os25ImporterTest {

	@Test
	public void performImport() throws FileNotFoundException, SQLException {
		// IMPORTANT download the database from ...
		// and add to the rsc folder of test bundle
		Os25ReferenceDataImporter importer = new Os25ReferenceDataImporter();
		Status retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				Os25ImporterTest.class.getResourceAsStream("/rsc/OS25_2026-08-01.xlsx"), 1);
		assertEquals(IStatus.OK, retStatus.getCode());

		ICodeElementService codeElementService = PortableServiceLoader.get(ICodeElementService.class);

		ICodeElement os25 = codeElementService
				.loadFromString("OS25", "OS00.010.1", null).get();
		assertNotNull(os25);
		assertNotNull(os25.getText());
		
	}

	@Test
	public void performUpdate() throws FileNotFoundException, SQLException {
		// IMPORTANT download the database from ...
		// and add to the rsc folder of test bundle
		Os25ReferenceDataImporter importer = new Os25ReferenceDataImporter();
		Status retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				Os25ImporterTest.class.getResourceAsStream("/rsc/OS25_2026-08-01.xlsx"), 1);
		assertEquals(IStatus.OK, retStatus.getCode());

		importer = new Os25ReferenceDataImporter();
		retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				Os25ImporterTest.class.getResourceAsStream("/rsc/OS25_2027-02-01.xlsx"), 1);
		assertEquals(IStatus.OK, retStatus.getCode());

		ICodeElementService codeElementService = PortableServiceLoader.get(ICodeElementService.class);

		LocalDate date26 = LocalDate.of(2026, 8, 1);
		LocalDate date27 = LocalDate.of(2027, 8, 1);

		IOs25Leistung os25_26 = (IOs25Leistung) codeElementService
				.loadFromString("OS25", "OS38.120.1", Map.of(ContextKeys.DATE, date26)).get();
		assertNotNull(os25_26);
		assertNotNull(os25_26.getText());

		IOs25Leistung os25_27 = (IOs25Leistung) codeElementService
				.loadFromString("OS25", "OS38.120.1", Map.of(ContextKeys.DATE, date27)).get();
		assertNotNull(os25_27);
		assertNotNull(os25_27.getText());
		assertNotEquals(os25_26.getSpezifikation(), os25_27.getSpezifikation());
	}
}
