package rescue.managers;

import rescue.models.IncidentStatus;
import rescue.models.RescueIncident;
import rescue.models.RescueTeam;
import rescue.models.RescueTeamMember;

import rescue.exceptions.InvalidCsvException;
import rescue.exceptions.RecordFileException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class FileManager {
    private static final String TEAM_HEADER =
            "teamId,area,animals,skills,equipment,onDuty,capacity,memberIds,memberNames";
    private static final String INCIDENT_HEADER =
            "incidentId,animal,location,condition,count,danger,risk,skills,equipment,contact,status,teamId";
    private final Path directory;

    public FileManager(Path directory) {
        this.directory = directory;
    }

    public IncidentManager loadRecords() throws IOException {
        IncidentManager manager = new IncidentManager();
        // Teams must exist before an incident can refer to one by its ID.
        readRows("teams.csv", TEAM_HEADER, row -> {
            RescueTeam team = new RescueTeam(row.get(0), row.get(1), row.get(2), row.get(3),
                    row.get(4), yesOrNo(row.get(5)), Integer.parseInt(row.get(6)));
            // The two roster cells contain CSV lists, so names may contain commas or quotes.
            List<String> ids = parse(row.get(7));
            List<String> names = parse(row.get(8));
            if (ids.size() != names.size() || ids.stream().distinct().count() != ids.size()) {
                throw new IllegalArgumentException("Invalid member roster.");
            }
            for (int i = 0; i < ids.size(); i++) {
                if (ids.get(i).isBlank() || names.get(i).isBlank()) {
                    throw new IllegalArgumentException("Missing member ID or name.");
                }
                team.addMember(ids.get(i), names.get(i));
            }
            manager.registerTeam(team);
        });
        readRows("incidents.csv", INCIDENT_HEADER, row -> {
            String animal = row.get(1);
            RescueIncident incident = new RescueIncident(animal, row.get(2), row.get(3),
                    Integer.parseInt(row.get(4)), yesOrNo(row.get(5)), row.get(6), row.get(7),
                    row.get(8), row.get(9));
            RescueTeam assigned = null;
            String teamId = row.get(11);
            if (!teamId.isEmpty()) {
                for (RescueTeam team : manager.getTeams()) {
                    if (team.getTeamId().equalsIgnoreCase(teamId)) {
                        assigned = team;
                        break;
                    }
                }
                if (assigned == null) throw new IllegalArgumentException("Unknown team: " + teamId);
            }
            manager.restoreIncident(row.get(0), incident);
            incident.restoreAssignment(IncidentStatus.valueOf(row.get(10)), assigned);
        });
        return manager;
    }

    private void readRows(String name, String header, java.util.function.Consumer<List<String>> load)
            throws IOException {
        List<String> lines;
        try {
            lines = Files.readAllLines(directory.resolve(name));
        } catch (IOException error) {
            throw new RecordFileException("Cannot read " + name, error);
        }
        if (lines.isEmpty() || !lines.get(0).equals(header)) {
            throw new InvalidCsvException(name + ": missing or incorrect header.");
        }
        int width = header.split(",").length;
        for (int i = 1; i < lines.size(); i++) {
            try {
                List<String> fields = parse(lines.get(i));
                if (fields.size() != width) throw new IllegalArgumentException("Wrong column count.");
                for (int col = 0; col < width; col++) {
                    // Only a pending incident's final teamId cell may be empty.
                    if (fields.get(col).isBlank() && !(header.equals(INCIDENT_HEADER) && col == width - 1)) {
                        throw new IllegalArgumentException("Missing value in column " + (col + 1));
                    }
                }
                load.accept(fields);
            } catch (IllegalArgumentException | IllegalStateException error) {
                throw new InvalidCsvException(name + ", line " + (i + 1) + ": " + error.getMessage(), error);
            }
        }
    }

    public void saveTeams(IncidentManager manager) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam team : manager.getTeams()) {
            List<String> ids = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (RescueTeamMember member : team.getMembers()) {
                ids.add(member.getUserId());
                names.add(member.getName());
            }
            lines.add(encode(List.of(team.getTeamId(), team.getArea(), team.getAnimalCategories(),
                    team.getSkills(), team.getEquipment(), String.valueOf(team.getAvailableForDuty()),
                    String.valueOf(team.getMaxIncidents()), encode(ids), encode(names))));
        }
        write("teams.csv", lines);
    }

    public void saveIncidents(IncidentManager manager) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (RescueIncident i : manager.getIncidents()) {
            RescueTeam team = i.getAssignedTeam();
            lines.add(encode(List.of(i.getIncidentId(), i.getAnimalType(), i.getLocation(),
                    i.getCondition(), String.valueOf(i.getAnimalCount()), String.valueOf(i.isImmediateDanger()),
                    i.getEnvironmentalRisk(), i.getRequiredSkills(), i.getRequiredEquipment(),
                    i.getReporterContact(), i.getStatus().name(), team == null ? "" : team.getTeamId())));
        }
        write("incidents.csv", lines);
    }

    public void writeReport(String report) throws IOException {
        write("rescue-report.txt", List.of(report));
    }

    private void write(String name, List<String> lines) throws IOException {
        try {
            // Finish writing a temporary file before replacing the previous complete file.
            Path temp = Files.createTempFile(directory, "rescue-", ".tmp");
            try {
                Files.write(temp, lines);
                Files.move(temp, directory.resolve(name), StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException error) {
            throw new RecordFileException("Cannot write " + name + ": " + error.getMessage(), error);
        }
    }

    private static boolean yesOrNo(String value) {
        if (value.equalsIgnoreCase("true")) return true;
        if (value.equalsIgnoreCase("false")) return false;
        throw new IllegalArgumentException("Expected true or false.");
    }

    private static String encode(List<String> fields) {
        List<String> escaped = new ArrayList<>();
        for (String field : fields) {
            if (field.contains(",") || field.contains("\"")) {
                field = "\"" + field.replace("\"", "\"\"") + "\"";
            }
            escaped.add(field);
        }
        return String.join(",", escaped);
    }

    // Console inputs occupy one line. Inside a quoted cell two quotes represent one quote.
    private static List<String> parse(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        boolean closed = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted && c == '"') {
                if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else {
                    quoted = false;
                    closed = true;
                }
            } else if (!quoted && c == ',') {
                fields.add(cell.toString());
                cell.setLength(0);
                closed = false;
            } else if (!quoted && c == '"' && cell.length() == 0 && !closed) {
                quoted = true;
            } else if (closed || (!quoted && c == '"')) {
                throw new IllegalArgumentException("Malformed quoted CSV field.");
            } else {
                cell.append(c);
            }
        }
        if (quoted) throw new IllegalArgumentException("Unclosed CSV quote.");
        fields.add(cell.toString());
        return fields;
    }
}
