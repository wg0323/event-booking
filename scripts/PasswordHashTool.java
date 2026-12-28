import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashTool {
    public static void main(String[] args) {
        if (args.length < 1) {
            throw new IllegalArgumentException("password argument required");
        }
        System.out.print(new BCryptPasswordEncoder(10).encode(args[0]));
    }
}
