package pe.upn.demospring.dto;

public record TokenResponse(String token, String tipo, long expiraEnSegundos) {
}
