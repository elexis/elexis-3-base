package ch.elexis.base.ch.arzttarife.model.test;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

import ch.elexis.base.ch.arzttarife.ambulatory.model.importer.AmbulatoryAllowanceImporterTest;
import ch.elexis.base.ch.arzttarife.ambulatory.model.importer.AmbulatoryTarifImporterTest;
import ch.elexis.base.ch.arzttarife.complementary.model.importer.ComplementaryImporterTest;
import ch.elexis.base.ch.arzttarife.nutrition.model.importer.NutritionImporterTest;
import ch.elexis.base.ch.arzttarife.occupational.model.importer.OccupationalImporterTest;
import ch.elexis.base.ch.arzttarife.os25.model.importer.Os25ImporterTest;
import ch.elexis.base.ch.arzttarife.pandemie.model.importer.PandemieImporterTest;
import ch.elexis.base.ch.arzttarife.physio.model.importer.PhysioImporterTest;
import ch.elexis.base.ch.arzttarife.ps25.model.importer.Ps25ImporterTest;
import ch.elexis.base.ch.arzttarife.psycho.model.importer.PsychoImporterTest;
import ch.elexis.base.ch.arzttarife.tardoc.model.importer.TardocReferenceDataImporterTest;
import ch.elexis.base.ch.arzttarife.tarmed.model.importer.TarmedReferenceDataImporterTest;
import ch.elexis.base.ch.arzttarife.tarmedallowance.model.importer.TarmedAllowanceImporterTest;

@RunWith(Suite.class)
@SuiteClasses({ Ps25ImporterTest.class, Os25ImporterTest.class, OccupationalImporterTest.class,
		PsychoImporterTest.class, NutritionImporterTest.class, PhysioImporterTest.class,
		TarmedAllowanceImporterTest.class, TarmedReferenceDataImporterTest.class, ComplementaryImporterTest.class,
		PandemieImporterTest.class, TardocReferenceDataImporterTest.class, AmbulatoryAllowanceImporterTest.class,
		AmbulatoryTarifImporterTest.class })
public class AllImporterTests {

}
