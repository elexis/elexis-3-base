package ch.elexis.base.ch.arzttarife.ps25.model.importer;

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

import ch.elexis.base.ch.arzttarife.occupational.model.importer.OccupationalImporterTest;
import ch.elexis.base.ch.arzttarife.ps25.IPs25Leistung;
import ch.elexis.core.cdi.PortableServiceLoader;
import ch.elexis.core.model.ICodeElement;
import ch.elexis.core.services.ICodeElementService;
import ch.elexis.core.services.ICodeElementService.ContextKeys;

public class Ps25ImporterTest {

	@Test
	public void performImport() throws FileNotFoundException, SQLException {
		// IMPORTANT download the database from ...
		// and add to the rsc folder of test bundle
		Ps25ReferenceDataImporter importer = new Ps25ReferenceDataImporter();
		Status retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				OccupationalImporterTest.class.getResourceAsStream("/rsc/PS25_2026-06-19.xlsx"), 1);
		assertEquals(IStatus.OK, retStatus.getCode());

		ICodeElementService codeElementService = PortableServiceLoader.get(ICodeElementService.class);

		ICodeElement ps25 = codeElementService
				.loadFromString("PS25", "PS06.110.2", null).get();
		assertNotNull(ps25);
		assertNotNull(ps25.getText());
		
	}

	@Test
	public void performUpdate() throws FileNotFoundException, SQLException {
		// IMPORTANT download the database from ...
		// and add to the rsc folder of test bundle
		Ps25ReferenceDataImporter importer = new Ps25ReferenceDataImporter();
		Status retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				OccupationalImporterTest.class.getResourceAsStream("/rsc/PS25_2026-06-19.xlsx"), 1);
		assertEquals(IStatus.OK, retStatus.getCode());

		importer = new Ps25ReferenceDataImporter();
		retStatus = (Status) importer.performImport(new NullProgressMonitor(),
				OccupationalImporterTest.class.getResourceAsStream("/rsc/PS25_2027-02-01.xlsx"), 1);
		assertEquals(IStatus.OK, retStatus.getCode());

		ICodeElementService codeElementService = PortableServiceLoader.get(ICodeElementService.class);

		LocalDate date26 = LocalDate.of(2026, 2, 1);
		LocalDate date27 = LocalDate.of(2027, 2, 1);

		IPs25Leistung ps25_26 = (IPs25Leistung) codeElementService
				.loadFromString("PS25", "PS38.120.1", Map.of(ContextKeys.DATE, date26))
				.get();
		assertNotNull(ps25_26);
		assertNotNull(ps25_26.getText());

		IPs25Leistung ps25_27 = (IPs25Leistung) codeElementService
				.loadFromString("PS25", "PS38.120.1", Map.of(ContextKeys.DATE, date27))
				.get();
		assertNotNull(ps25_27);
		assertNotNull(ps25_27.getText());
		assertNotEquals(ps25_26.getSpezifikation(), ps25_27.getSpezifikation());
	}
}
