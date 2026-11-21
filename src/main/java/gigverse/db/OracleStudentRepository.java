package gigverse.db;

import gigverse.bl.domain.ClientProfile;
import gigverse.bl.domain.FreelancerProfile;
import gigverse.bl.domain.PayoutAccount;
import gigverse.bl.domain.PortfolioItem;
import gigverse.bl.domain.Skill;
import gigverse.bl.domain.Student;
import gigverse.bl.domain.StudentStatus;
import gigverse.bl.repository.StudentRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class OracleStudentRepository implements StudentRepository {

    private final Database db;

    public OracleStudentRepository(Database db) {
        this.db = db;
    }

    @Override
    public Optional<Student> findById(UUID userId) {
        return db.withConnection(c -> loadStudentBy(c, "s.user_id = ?", userId.toString()));
    }

    @Override
    public Optional<Student> findByEmailOrId(String emailOrId) {
        return db.withConnection(c -> loadStudentBy(c,
                "(LOWER(s.university_email) = LOWER(?) OR s.university_roll_no = ? OR s.user_id = ?)",
                emailOrId, emailOrId, emailOrId));
    }

    @Override
    public boolean existsByEmailOrId(String emailOrId) {
        String sql = "SELECT 1 FROM students WHERE LOWER(university_email) = LOWER(?) "
                + "OR university_roll_no = ? OR user_id = ?";
        return db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, emailOrId);
                ps.setString(2, emailOrId);
                ps.setString(3, emailOrId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    @Override
    public Optional<ClientProfile> findClientProfile(UUID userId) {
        return db.withConnection(c -> Optional.ofNullable(loadClientProfile(c, userId.toString())));
    }

    @Override
    public Optional<FreelancerProfile> findFreelancerProfile(UUID userId) {
        return db.withConnection(c -> Optional.ofNullable(loadFreelancerProfile(c, userId.toString())));
    }

    @Override
    public void save(Student student) {
        db.transactional(() -> db.withConnection(c -> {
            upsertStudent(c, student);
            upsertClientProfile(c, student.getClientProfile());
            upsertFreelancerProfile(c, student.getFreelancerProfile());
            savePayoutAccount(c, student.getFreelancerProfile());
            saveFreelancerSkills(c, student.getFreelancerProfile());
            savePortfolio(c, student.getFreelancerProfile());
            return null;
        }));
    }

    @Override
    public List<Skill> findAllSkills() {
        String sql = "SELECT skill_id, name FROM skills ORDER BY name";
        return db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                List<Skill> skills = new ArrayList<>();
                while (rs.next()) {
                    skills.add(new Skill(rs.getLong("skill_id"), rs.getString("name")));
                }
                return skills;
            }
        });
    }

    private Optional<Student> loadStudentBy(Connection c, String where, String... params) throws SQLException {
        String sql = "SELECT user_id, university_id, name, university_email, university_roll_no, program, "
                + "password_hash, status, enrollment_valid_until FROM students s WHERE " + where;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                String userIdStr = rs.getString("user_id");
                UUID userId = UUID.fromString(userIdStr);
                ClientProfile client = loadClientProfile(c, userIdStr);
                FreelancerProfile freelancer = loadFreelancerProfile(c, userIdStr);
                Student student = Student.restore(
                        userId,
                        rs.getString("name"),
                        rs.getString("university_email"),
                        rs.getString("university_id"),
                        rs.getString("university_roll_no"),
                        rs.getString("program"),
                        rs.getString("password_hash"),
                        StudentStatus.valueOf(rs.getString("status")),
                        rs.getObject("enrollment_valid_until", LocalDate.class),
                        client,
                        freelancer
                );
                return Optional.of(student);
            }
        }
    }

    private ClientProfile loadClientProfile(Connection c, String userId) throws SQLException {
        String sql = "SELECT average_rating, rating_count, cancellation_count FROM client_profiles WHERE user_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return ClientProfile.restore(
                        UUID.fromString(userId),
                        fetchUniversityId(c, userId),
                        rs.getDouble("average_rating"),
                        rs.getInt("rating_count"),
                        rs.getInt("cancellation_count")
                );
            }
        }
    }

    private FreelancerProfile loadFreelancerProfile(Connection c, String userId) throws SQLException {
        String sql = "SELECT average_rating, rating_count FROM freelancer_profiles WHERE user_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return FreelancerProfile.restore(
                        UUID.fromString(userId),
                        rs.getDouble("average_rating"),
                        rs.getInt("rating_count"),
                        loadFreelancerSkills(c, userId),
                        loadPortfolioItems(c, userId),
                        loadPayoutAccount(c, userId)
                );
            }
        }
    }

    private String fetchUniversityId(Connection c, String userId) throws SQLException {
        String sql = "SELECT university_id FROM students WHERE user_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("university_id") : null;
            }
        }
    }

    private Set<Skill> loadFreelancerSkills(Connection c, String userId) throws SQLException {
        String sql = "SELECT s.skill_id, s.name FROM freelancer_skills fs "
                + "JOIN skills s ON s.skill_id = fs.skill_id WHERE fs.user_id = ? ORDER BY s.name";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                Set<Skill> skills = new LinkedHashSet<>();
                while (rs.next()) {
                    skills.add(new Skill(rs.getLong("skill_id"), rs.getString("name")));
                }
                return skills;
            }
        }
    }

    private PayoutAccount loadPayoutAccount(Connection c, String userId) throws SQLException {
        String sql = "SELECT account_ref, account_title, provider FROM payout_accounts WHERE user_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return PayoutAccount.restore(
                        rs.getString("account_ref"),
                        rs.getString("account_title"),
                        rs.getString("provider")
                );
            }
        }
    }

    private List<PortfolioItem> loadPortfolioItems(Connection c, String userId) throws SQLException {
        String sql = "SELECT item_id, title, description, category, link_or_file, completion_date "
                + "FROM portfolio_items WHERE user_id = ? ORDER BY item_id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<PortfolioItem> items = new ArrayList<>();
                while (rs.next()) {
                    long itemId = rs.getLong("item_id");
                    items.add(PortfolioItem.restore(
                            itemId,
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getString("category"),
                            rs.getString("link_or_file"),
                            rs.getObject("completion_date", LocalDate.class),
                            loadPortfolioItemSkills(c, itemId)
                    ));
                }
                return items;
            }
        }
    }

    private Set<Skill> loadPortfolioItemSkills(Connection c, long itemId) throws SQLException {
        String sql = "SELECT s.skill_id, s.name FROM portfolio_item_skills pis "
                + "JOIN skills s ON s.skill_id = pis.skill_id WHERE pis.item_id = ? ORDER BY s.name";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                Set<Skill> skills = new LinkedHashSet<>();
                while (rs.next()) {
                    skills.add(new Skill(rs.getLong("skill_id"), rs.getString("name")));
                }
                return skills;
            }
        }
    }

    private void upsertStudent(Connection c, Student student) throws SQLException {
        int updated = executeUpdate(c,
                "UPDATE students SET university_id = ?, name = ?, university_email = ?, university_roll_no = ?, "
                        + "program = ?, password_hash = ?, status = ?, enrollment_valid_until = ? WHERE user_id = ?",
                ps -> {
                    ps.setString(1, student.getUniversityId());
                    ps.setString(2, student.getName());
                    ps.setString(3, student.getUniversityEmail());
                    ps.setString(4, student.getUniversityRollNo());
                    ps.setString(5, student.getProgram());
                    ps.setString(6, student.getPasswordHash());
                    ps.setString(7, student.getStatus().name());
                    ps.setDate(8, Date.valueOf(student.getEnrollmentValidUntil()));
                    ps.setString(9, student.getUserId().toString());
                });
        if (updated == 0) {
            executeUpdate(c,
                    "INSERT INTO students (user_id, university_id, name, university_email, university_roll_no, "
                            + "program, password_hash, status, enrollment_valid_until) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    ps -> {
                        ps.setString(1, student.getUserId().toString());
                        ps.setString(2, student.getUniversityId());
                        ps.setString(3, student.getName());
                        ps.setString(4, student.getUniversityEmail());
                        ps.setString(5, student.getUniversityRollNo());
                        ps.setString(6, student.getProgram());
                        ps.setString(7, student.getPasswordHash());
                        ps.setString(8, student.getStatus().name());
                        ps.setDate(9, Date.valueOf(student.getEnrollmentValidUntil()));
                    });
        }
    }

    private void upsertClientProfile(Connection c, ClientProfile profile) throws SQLException {
        if (profile == null) {
            return;
        }
        int updated = executeUpdate(c,
                "UPDATE client_profiles SET average_rating = ?, rating_count = ?, cancellation_count = ? WHERE user_id = ?",
                ps -> {
                    ps.setDouble(1, profile.getAverageRating());
                    ps.setInt(2, profile.getRatingCount());
                    ps.setInt(3, profile.getCancellationCount());
                    ps.setString(4, profile.getUserId().toString());
                });
        if (updated == 0) {
            executeUpdate(c,
                    "INSERT INTO client_profiles (user_id, average_rating, rating_count, cancellation_count) "
                            + "VALUES (?, ?, ?, ?)",
                    ps -> {
                        ps.setString(1, profile.getUserId().toString());
                        ps.setDouble(2, profile.getAverageRating());
                        ps.setInt(3, profile.getRatingCount());
                        ps.setInt(4, profile.getCancellationCount());
                    });
        }
    }

    private void upsertFreelancerProfile(Connection c, FreelancerProfile profile) throws SQLException {
        if (profile == null) {
            return;
        }
        int updated = executeUpdate(c,
                "UPDATE freelancer_profiles SET average_rating = ?, rating_count = ? WHERE user_id = ?",
                ps -> {
                    ps.setDouble(1, profile.getAverageRating());
                    ps.setInt(2, profile.getRatingCount());
                    ps.setString(3, profile.getUserId().toString());
                });
        if (updated == 0) {
            executeUpdate(c,
                    "INSERT INTO freelancer_profiles (user_id, average_rating, rating_count) VALUES (?, ?, ?)",
                    ps -> {
                        ps.setString(1, profile.getUserId().toString());
                        ps.setDouble(2, profile.getAverageRating());
                        ps.setInt(3, profile.getRatingCount());
                    });
        }
    }

    private void savePayoutAccount(Connection c, FreelancerProfile profile) throws SQLException {
        if (profile == null) {
            return;
        }
        executeUpdate(c, "DELETE FROM payout_accounts WHERE user_id = ?",
                ps -> ps.setString(1, profile.getUserId().toString()));
        PayoutAccount account = profile.getPayoutAccount();
        if (account != null) {
            executeUpdate(c,
                    "INSERT INTO payout_accounts (user_id, account_ref, account_title, provider) VALUES (?, ?, ?, ?)",
                    ps -> {
                        ps.setString(1, profile.getUserId().toString());
                        ps.setString(2, account.getAccountRef());
                        ps.setString(3, account.getAccountTitle());
                        ps.setString(4, account.getProvider());
                    });
        }
    }

    private void saveFreelancerSkills(Connection c, FreelancerProfile profile) throws SQLException {
        if (profile == null) {
            return;
        }
        executeUpdate(c, "DELETE FROM freelancer_skills WHERE user_id = ?",
                ps -> ps.setString(1, profile.getUserId().toString()));
        for (Skill skill : profile.getSkills()) {
            if (skill == null || skill.getSkillId() == null) {
                continue;
            }
            executeUpdate(c,
                    "INSERT INTO freelancer_skills (user_id, skill_id) VALUES (?, ?)",
                    ps -> {
                        ps.setString(1, profile.getUserId().toString());
                        ps.setLong(2, skill.getSkillId());
                    });
        }
    }

    private void savePortfolio(Connection c, FreelancerProfile profile) throws SQLException {
        if (profile == null) {
            return;
        }
        String userId = profile.getUserId().toString();
        List<Long> keepIds = new ArrayList<>();
        for (PortfolioItem item : profile.getPortfolio()) {
            if (item.getItemId() != null) {
                keepIds.add(item.getItemId());
            }
        }
        deleteRemovedPortfolioItems(c, userId, keepIds);
        for (PortfolioItem item : profile.getPortfolio()) {
            if (item.getItemId() == null) {
                insertPortfolioItem(c, userId, item);
            } else {
                updatePortfolioItem(c, userId, item);
            }
            replacePortfolioItemSkills(c, item.getItemId(), item.getSkills());
        }
    }

    private void deleteRemovedPortfolioItems(Connection c, String userId, List<Long> keepIds) throws SQLException {
        if (keepIds.isEmpty()) {
            executeUpdate(c,
                    "DELETE FROM portfolio_item_skills WHERE item_id IN (SELECT item_id FROM portfolio_items WHERE user_id = ?)",
                    ps -> ps.setString(1, userId));
            executeUpdate(c, "DELETE FROM portfolio_items WHERE user_id = ?",
                    ps -> ps.setString(1, userId));
            return;
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(keepIds.size(), "?"));
        String delSkills = "DELETE FROM portfolio_item_skills WHERE item_id IN ("
                + "SELECT item_id FROM portfolio_items WHERE user_id = ? AND item_id NOT IN (" + placeholders + "))";
        executeUpdate(c, delSkills, ps -> {
            int idx = 1;
            ps.setString(idx++, userId);
            for (Long id : keepIds) {
                ps.setLong(idx++, id);
            }
        });
        String delItems = "DELETE FROM portfolio_items WHERE user_id = ? AND item_id NOT IN (" + placeholders + ")";
        executeUpdate(c, delItems, ps -> {
            int idx = 1;
            ps.setString(idx++, userId);
            for (Long id : keepIds) {
                ps.setLong(idx++, id);
            }
        });
    }

    private void insertPortfolioItem(Connection c, String userId, PortfolioItem item) throws SQLException {
        String sql = "INSERT INTO portfolio_items (user_id, title, description, category, link_or_file, completion_date) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, new String[]{"ITEM_ID"})) {
            ps.setString(1, userId);
            ps.setString(2, item.getTitle());
            if (item.getDescription() == null) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, item.getDescription());
            }
            ps.setString(4, item.getCategory());
            ps.setString(5, item.getLinkOrFile());
            ps.setDate(6, Date.valueOf(item.getCompletionDate()));
            ps.executeUpdate();
            long itemId = extractGeneratedId(ps, item.getItemId());
            item.assignId(itemId);
        }
    }

    private void updatePortfolioItem(Connection c, String userId, PortfolioItem item) throws SQLException {
        String sql = "UPDATE portfolio_items SET title = ?, description = ?, category = ?, link_or_file = ?, completion_date = ? "
                + "WHERE item_id = ? AND user_id = ?";
        int updated;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, item.getTitle());
            if (item.getDescription() == null) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, item.getDescription());
            }
            ps.setString(3, item.getCategory());
            ps.setString(4, item.getLinkOrFile());
            ps.setDate(5, Date.valueOf(item.getCompletionDate()));
            ps.setLong(6, item.getItemId());
            ps.setString(7, userId);
            updated = ps.executeUpdate();
        }
        if (updated == 0) {
            insertPortfolioItem(c, userId, item);
        }
    }

    private void replacePortfolioItemSkills(Connection c, Long itemId, Set<Skill> skills) throws SQLException {
        if (itemId == null) {
            return;
        }
        executeUpdate(c, "DELETE FROM portfolio_item_skills WHERE item_id = ?",
                ps -> ps.setLong(1, itemId));
        if (skills == null) {
            return;
        }
        for (Skill skill : skills) {
            if (skill == null || skill.getSkillId() == null) {
                continue;
            }
            executeUpdate(c,
                    "INSERT INTO portfolio_item_skills (item_id, skill_id) VALUES (?, ?)",
                    p -> {
                        p.setLong(1, itemId);
                        p.setLong(2, skill.getSkillId());
                    });
        }
    }

    private long extractGeneratedId(PreparedStatement ps, Long fallback) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getLong(1);
            }
        }
        if (fallback != null) {
            return fallback;
        }
        throw new SQLException("Failed to retrieve generated portfolio item id.");
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private int executeUpdate(Connection c, String sql, Binder binder) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            return ps.executeUpdate();
        }
    }
}
