package ch.elexis.base.ch.arzttarife.tardoc.tarifmatcher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.IOUtils;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.slf4j.LoggerFactory;

import ch.elexis.core.utils.CoreUtil;
import ch.oaat_otma.PatientCase;
import ch.oaat_otma.grouper.ClassificationSystemReader;
import ch.oaat_otma.grouper.GrouperResult;
import ch.oaat_otma.grouper.PCSError;
import ch.oaat_otma.grouper.PatientClassificationSystem;
import ch.oaat_otma.grouper.interpreter.PcsNode;
import ch.oaat_otma.grouper.interpreter.Table;
import ch.oaat_otma.grouper.parser.ParseError;

@Component(service = PatientClassificationSystemService.class)
public class PatientClassificationSystemService {

	private static final String LKAAT_FILENAME_2026 = "system_ambP_11c_260402_lkaat.json";

	private static final String LKAAT_FILENAME_2027 = "system_ambP_1.2_lkaat_261125.json";
	
	private PatientClassificationSystem classificationSystem2027;

	private PatientClassificationSystem classificationSystem2026;

	@Activate
	public void activate() {
		File rootDir = CoreUtil.getWritableUserDir();
		File tarifmatcherdir = new File(rootDir, "tarifmatcher");
		if (!tarifmatcherdir.exists()) {
			tarifmatcherdir.mkdir();
		}
		File lkaatFile = new File(tarifmatcherdir, LKAAT_FILENAME_2026);
		try (OutputStream out = new FileOutputStream(new File(tarifmatcherdir, LKAAT_FILENAME_2026))) {
			IOUtils.copy(
					PatientClassificationSystemService.class.getResourceAsStream("/rsc/grouper/" + LKAAT_FILENAME_2026),
					out);
			ClassificationSystemReader reader = new ClassificationSystemReader();
			classificationSystem2026 = reader.readFromFile(lkaatFile);

			List<PCSError> errors = classificationSystem2026.check();
			assert (errors.size() == 0);
		} catch (IOException | ParseError e) {
			LoggerFactory.getLogger(getClass()).error("Error initializing Casemaster", e);
		}

		lkaatFile = new File(tarifmatcherdir, LKAAT_FILENAME_2027);
		try (OutputStream out = new FileOutputStream(new File(tarifmatcherdir, LKAAT_FILENAME_2027))) {
			IOUtils.copy(
					PatientClassificationSystemService.class
							.getResourceAsStream("/rsc/grouper/27/" + LKAAT_FILENAME_2027),
					out);
			ClassificationSystemReader reader = new ClassificationSystemReader();
			classificationSystem2027 = reader.readFromFile(lkaatFile);

			List<PCSError> errors = classificationSystem2027.check();
			assert (errors.size() == 0);
		} catch (IOException | ParseError e) {
			LoggerFactory.getLogger(getClass()).error("Error initializing Casemaster", e);
		}

	}

	public GrouperResult getResult(PatientCase patientCase) {
		return getClassificationSystem(patientCase.getEntryDate()).evaluate(patientCase);
	}

	public Map<String, List<String>> getIcdDiagnosisInfo(String triggerCode, LocalDate localDate) {
		PatientClassificationSystem classificationSystem = getClassificationSystem(localDate);
		Map<String, List<String>> ret = new HashMap<>();
		// C08.GE.0010
		String code = triggerCode.replace(".", "");
		// nodes with code
		List<PcsNode> listNodes = classificationSystem.getNodes().stream().filter(n -> n.getLogicSource() != null
				&& n.getLogicSource().contains("in list") && n.getLogicSource().contains(triggerCode)).toList();
		for (PcsNode listNode : listNodes) {
			// main diagnosis nodes
			List<PcsNode> mainDiagnosisNodes = getDiagnosisNodes(listNode);
			for (PcsNode mainDiagnosisNode : mainDiagnosisNodes) {
				List<String> chapterDiagnosis = ret.get(mainDiagnosisNode.getChapterCode());
				if (chapterDiagnosis == null) {
					chapterDiagnosis = new ArrayList<String>();
				}
				chapterDiagnosis
						.addAll(classificationSystem.getTableMap().get(mainDiagnosisNode.getChapterCode()).codes);
				ret.put(mainDiagnosisNode.getChapterCode(), chapterDiagnosis);
			}
		}
		// tables with code
		List<Table> tables = classificationSystem.getTables().stream()
				.filter(t -> t.codes.contains(code) && t.name.startsWith(code.substring(0, 3)))
				.toList();
		List<String> tableNames = tables.stream().map(t -> t.name).toList();
		for (String tableName : tableNames) {
			// node with table
			List<PcsNode> tableNodes = classificationSystem.getNodes().stream().filter(n -> n.getLogicSource() != null
					&& n.getLogicSource().contains("in table") && n.getLogicSource().contains(tableName)).toList();
			for (PcsNode tableNode : tableNodes) {
				// main diagnosis nodes
				List<PcsNode> mainDiagnosisNodes = getDiagnosisNodes(tableNode);
				for (PcsNode mainDiagnosisNode : mainDiagnosisNodes) {
					List<String> chapterDiagnosis = ret.get(mainDiagnosisNode.getChapterCode());
					if (chapterDiagnosis == null) {
						chapterDiagnosis = new ArrayList<String>();
					}
					chapterDiagnosis
							.addAll(classificationSystem.getTableMap().get(mainDiagnosisNode.getChapterCode()).codes);
					ret.put(mainDiagnosisNode.getChapterCode(), chapterDiagnosis);
				}
			}
		}
		return ret;
	}

	private PatientClassificationSystem getClassificationSystem(LocalDate date) {
		if (date.getYear() == 2026) {
			return classificationSystem2026;
		} else if (date.getYear() == 2027) {
			return classificationSystem2027;
		}
		throw new IllegalStateException("No classification system for year of patient case [" + date.getYear() + "]");
	}

	private List<PcsNode> getDiagnosisNodes(PcsNode tableNode) {
		List<PcsNode> ret = new ArrayList<>();
		PcsNode parent = tableNode.getParent();
		while (parent != null) {
			if (parent.getLogicSource().contains("main_diagnosis")) {
				ret.add(parent);
			}
			parent = parent.getParent();
		}
		return ret;
	}
}
