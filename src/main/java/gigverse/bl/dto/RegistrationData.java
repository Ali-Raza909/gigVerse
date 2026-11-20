package gigverse.bl.dto;

public record RegistrationData(
        String name,
        String universityEmail,
        String universityId,
        String universityRollNo,
        String program,
        String password
) {
}
