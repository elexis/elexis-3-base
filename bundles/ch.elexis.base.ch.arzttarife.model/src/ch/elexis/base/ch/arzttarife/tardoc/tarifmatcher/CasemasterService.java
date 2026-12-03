package ch.elexis.base.ch.arzttarife.tardoc.tarifmatcher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.slf4j.LoggerFactory;

import ch.elexis.core.model.IBillable;
import ch.elexis.core.model.IBilled;
import ch.elexis.core.model.IDiagnosisReference;
import ch.elexis.core.model.IEncounter;
import ch.elexis.core.model.verrechnet.Constants;
import ch.elexis.core.types.Gender;
import ch.elexis.core.utils.CoreUtil;
import ch.oaat_otma.Diagnosis;
import ch.oaat_otma.Service;
import ch.oaat_otma.Side;
import ch.oaat_otma.Tarpo;
import ch.oaat_otma.casemaster.Casemaster;
import ch.oaat_otma.casemaster.CasemasterResult;
import ch.oaat_otma.casemaster.Patient;
import ch.oaat_otma.casemaster.Session;
import ch.oaat_otma.grouper.parser.ParseError;

@Component(service = CasemasterService.class)
public class CasemasterService {

	private static final String CAP_ASSIGNMENT_FILENAME_2026 = "system_ambP_V11c_260402_cap_assignment.json";

	private static final String CAP_ASSIGNMENT_FILENAME_2027 = "system_ambP_V12_cap_assignment_261125.json";

	private Casemaster caseMaster2027;
	
	private Casemaster caseMaster2026;

	@Activate
	public void activate() {
		File rootDir = CoreUtil.getWritableUserDir();
		File tarifmatcherdir = new File(rootDir, "tarifmatcher");
		if (!tarifmatcherdir.exists()) {
			tarifmatcherdir.mkdir();
		}
		File capAssignmentFile = new File(tarifmatcherdir, CAP_ASSIGNMENT_FILENAME_2026);
		try (OutputStream out = new FileOutputStream(new File(tarifmatcherdir, CAP_ASSIGNMENT_FILENAME_2026))) {
			IOUtils.copy(CasemasterService.class.getResourceAsStream("/rsc/casemaster/" + CAP_ASSIGNMENT_FILENAME_2026),
					out);
			caseMaster2026 = new Casemaster(capAssignmentFile);
		} catch (IOException | ParseError e) {
			LoggerFactory.getLogger(getClass()).error("Error initializing Casemaster", e);
		}
		capAssignmentFile = new File(tarifmatcherdir, CAP_ASSIGNMENT_FILENAME_2027);
		try (OutputStream out = new FileOutputStream(new File(tarifmatcherdir, CAP_ASSIGNMENT_FILENAME_2027))) {
			IOUtils.copy(
					CasemasterService.class.getResourceAsStream("/rsc/casemaster/27/" + CAP_ASSIGNMENT_FILENAME_2027),
					out);
			caseMaster2027 = new Casemaster(capAssignmentFile);
		} catch (IOException | ParseError e) {
			LoggerFactory.getLogger(getClass()).error("Error initializing Casemaster", e);
		}
	}

	public CasemasterResult getResult(IBilled billed, IEncounter encounter) {
		int sessionIdx = 1;
		List<Session> sessions = new ArrayList<>();
//		List<IEncounter> encounters = encounter.getCoverage().getEncounters().stream()
//				.filter(e -> e.getInvoice() == null || e.getInvoiceState() == InvoiceState.CANCELLED).toList();
		List<IEncounter> encounters = Collections.singletonList(encounter);
		for (IEncounter iEncounter : encounters) {
			Session session = new Session(sessionIdx++, iEncounter.getDate());
			for (IDiagnosisReference diagnose : iEncounter.getDiagnoses()) {
				if (StringUtils.isNotBlank(diagnose.getCodeSystemName())) {
					if (diagnose.getCodeSystemName().toLowerCase().contains("icd")) {
						session.setDiagnosis(new Diagnosis(diagnose.getCode()));
						break;
					}
					if (diagnose.getCodeSystemName().toLowerCase().contains("ti-code")) {
						session.setDiagnosis(new Diagnosis(diagnose.getCode()));
					}
				}
			}
			if (iEncounter.equals(encounter)) {
				addBilled(billed, session);
			}
			for (IBilled encounterBilled : iEncounter.getBilled()) {
				// can be samed billed if incremented, added before skip
				if (!encounterBilled.equals(billed)) {
					addBilled(encounterBilled, session);
				}
			}
			addTarposReferences(session, iEncounter.getBilled());
			sessions.add(session);
		}
		Patient patient = new Patient();
		patient.setBirthDate(encounters.get(0).getPatient().getDateOfBirth().toLocalDate());
		patient.setSex(encounters.get(0).getPatient().getGender() == Gender.FEMALE ? "W" : "M");
		patient.setSessions(sessions);
		if (billed.getEncounter().getDate().getYear() == 2026) {
			return caseMaster2026.apply(patient);
		} else if (billed.getEncounter().getDate().getYear() == 2027) {
			return caseMaster2027.apply(patient);
		}
		throw new IllegalStateException(
				"No case master for year of encounter [" + billed.getEncounter().getDate().getYear() + "]");
	}

	private void addTarposReferences(Session session, List<IBilled> billed) {
		for (IBilled iBilled : billed) {
			if (StringUtils.isNotBlank((String) iBilled.getExtInfo("Bezug"))) {
				String referenceCode = noDots((String) iBilled.getExtInfo("Bezug"));
				Optional<Tarpo> refFrom = session.getTarpos().stream()
						.filter(tp -> noDots(iBilled.getCode()).equals(tp.code))
						.findAny();
				Optional<Tarpo> refTo = session.getTarpos().stream()
						.filter(tp -> tp.code.equals(referenceCode))
						.findAny();
				if (refFrom.isPresent() && refTo.isPresent()) {
					refFrom.get().setReferenceTarpo(refTo.get());
				}
			}
		}
	}

	private String noDots(String string) {
		return string.replace(".", "");
	}

	private void addBilled(IBilled billed, Session session) {
		IBillable billable = billed.getBillable();
		if (billable != null) {
			if (billable.getCodeSystemName() != null) {
				if (billable.getCodeSystemName().toLowerCase().contains("tardoc")
						|| billable.getCodeSystemName().toLowerCase().contains("ambulantepauschalen")) {
					session.addService(new Service(billable.getCode(), getSide(billed),
							Double.valueOf(billed.getAmount()).intValue(), billed.getEncounter().getDate(),
							session.number));
				}
				if (billable.getCodeSystemName().toLowerCase().contains("tardoc")) {
					session.addTarpo(new Tarpo(billable.getCode(), billable.getCodeSystemCode(), billed.getAmount(),
							billed.getEncounter().getDate(), billed.getAmount(), (billed.getPrice().getCents() / 100),
							getSide(billed)));
				}
			} else {
				LoggerFactory.getLogger(getClass()).warn("No code system name for billable [" + billable.getId() + "]");
			}
		} else {
			LoggerFactory.getLogger(getClass()).warn("No billable for billed [" + billed.getId() + "]");
		}
	}

	private Side getSide(IBilled billed) {
		if (StringUtils.isNotBlank((String) billed.getExtInfo(Constants.FLD_EXT_SIDE))) {
			String side = (String) billed.getExtInfo(Constants.FLD_EXT_SIDE);
			if (Constants.SIDE_L.equals(side)) {
				return Side.L;
			} else if (Constants.SIDE_R.equals(side)) {
				return Side.R;
			}
		}
		return Side.NONE;
	}
}
