    package userservice.service;

    import io.jsonwebtoken.Claims;
    import io.jsonwebtoken.Jwts;
    import io.jsonwebtoken.io.Decoders;
    import io.jsonwebtoken.security.Keys;
    import org.springframework.beans.factory.annotation.Autowired;
    import org.springframework.beans.factory.annotation.Value;
    import org.springframework.stereotype.Component;
    import userservice.repository.UserRepository;

    import javax.crypto.SecretKey;
    import java.security.Key;
    import java.util.Date;
    import java.util.HashMap;
    import java.util.Map;
    import java.util.function.Function;

    @Component
    public class JwtService {

        @Value("${jwt.secret.key}")
        public String JWT_SECRET_KEY;

        private static final long EXPIRATION_TIME = 60 * 60 * 1000;

        public String generateToken(String username, String role) {
            Map<String, Object> claims = new HashMap<>();
            claims.put("role", role);
            return createToken(claims, username);
        }

        private String createToken(Map<String, Object> claims, String subject) {

            return Jwts.builder()
                    .subject(subject)
                    .claims(claims)
                    .issuedAt(new Date())
                    .expiration(new Date((System.currentTimeMillis() + EXPIRATION_TIME)))
                    .signWith(getSigningKey())
                    .compact();
        }

        private Key getSigningKey() {
            byte[] keyBytes = Decoders.BASE64.decode(JWT_SECRET_KEY);
            return Keys.hmacShaKeyFor(keyBytes);
        }

        public String extractUsername(String token) {
            return extractClaim(token, Claims::getSubject);
        }

        public Date extractExpiration(String token) {
            return extractClaim(token, Claims::getExpiration);
        }

        public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
            final Claims claims = extractAllClaims(token);
            return claimsResolver.apply(claims);
        }

        private Claims extractAllClaims(String token) {
            return Jwts
                    .parser()
                    .verifyWith((SecretKey) getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        }

        private Boolean isTokenExpired(String token) {
            return extractExpiration(token).before(new Date());
        }

        public Boolean validateToken(String token, String name) {
            final String username = extractUsername(token);
            return (username.equals(name) && !isTokenExpired(token));
        }

    }