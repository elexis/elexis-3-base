package ch.elexis.base.ch.arzttarife.tardoc.tarifmatcher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import org.apache.commons.io.IOUtils;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.slf4j.LoggerFactory;

import ch.elexis.core.utils.CoreUtil;
import ch.oaat_otma.PatientCase;
import ch.oaat_otma.grouper.parser.ParseError;
import ch.oaat_otma.mapper.Mapper;
import ch.oaat_otma.mapper.MapperResult;
import ch.oaat_otma.mapper.ServiceCatalog;
import ch.oaat_otma.mapper.TardocCatalog;

@Component(service = MapperService.class)
public class MapperService {

	private static final String TARDOC_FILENAME_2026 = "tardoc_TARDOC_1.4c_251128_de.json";
	private static final String LKAAT_FILENAME_2026 = "lkaat_1.0c_251128.json";

	private static final String TARDOC_FILENAME_2027 = "tardoc_TARDOC_1.5_de_261125.json";
	private static final String LKAAT_FILENAME_2027 = "lkaat_1.1_261125.json";
	
	private Mapper mapper2027;

	private Mapper mapper2026;

	@Activate
	public void activate() {
		TardocCatalog tardocCatalog = null;
		ServiceCatalog serviceCatalog = null;

		File rootDir = CoreUtil.getWritableUserDir();
		File tarifmatcherdir = new File(rootDir, "tarifmatcher");
		if (!tarifmatcherdir.exists()) {
			tarifmatcherdir.mkdir();
		}
		File tardocFile = new File(tarifmatcherdir, TARDOC_FILENAME_2026);
		try (OutputStream out = new FileOutputStream(new File(tarifmatcherdir, TARDOC_FILENAME_2026))) {
			IOUtils.copy(MapperService.class.getResourceAsStream("/rsc/mapper/" + TARDOC_FILENAME_2026),
					out);
			tardocCatalog = TardocCatalog.readCatalog(tardocFile);
		} catch (IOException | ParseError e) {
			LoggerFactory.getLogger(getClass()).error("Error initializing Mapper", e);
		}
		File lkaatFile = new File(tarifmatcherdir, LKAAT_FILENAME_2026);
		try (OutputStream out = new FileOutputStream(new File(tarifmatcherdir, LKAAT_FILENAME_2026))) {
			IOUtils.copy(MapperService.class.getResourceAsStream("/rsc/mapper/" + LKAAT_FILENAME_2026), out);
			serviceCatalog = ServiceCatalog.readCatalog(lkaatFile);
		} catch (IOException | ParseError e) {
			LoggerFactory.getLogger(getClass()).error("Error initializing Mapper", e);
		}
		mapper2026 = new Mapper(serviceCatalog, tardocCatalog);

		tardocFile = new File(tarifmatcherdir, TARDOC_FILENAME_2027);
		try (OutputStream out = new FileOutputStream(new File(tarifmatcherdir, TARDOC_FILENAME_2027))) {
			IOUtils.copy(MapperService.class.getResourceAsStream("/rsc/mapper/27/" + TARDOC_FILENAME_2027), out);
			tardocCatalog = TardocCatalog.readCatalog(tardocFile);
		} catch (IOException | ParseError e) {
			LoggerFactory.getLogger(getClass()).error("Error initializing Mapper", e);
		}
		lkaatFile = new File(tarifmatcherdir, LKAAT_FILENAME_2027);
		try (OutputStream out = new FileOutputStream(new File(tarifmatcherdir, LKAAT_FILENAME_2027))) {
			IOUtils.copy(MapperService.class.getResourceAsStream("/rsc/mapper/27/" + LKAAT_FILENAME_2027), out);
			serviceCatalog = ServiceCatalog.readCatalog(lkaatFile);
		} catch (IOException | ParseError e) {
			LoggerFactory.getLogger(getClass()).error("Error initializing Mapper", e);
		}
		mapper2027 = new Mapper(serviceCatalog, tardocCatalog);
	}

	public MapperResult getResult(PatientCase patientCase) {
		if (patientCase.getEntryDate().getYear() == 2026) {
			return mapper2026.map(patientCase);
		} else if (patientCase.getEntryDate().getYear() == 2027) {
			return mapper2027.map(patientCase);
		}
		throw new IllegalStateException(
				"No mapper for year of patient case [" + patientCase.getEntryDate().getYear() + "]");
	}
}
