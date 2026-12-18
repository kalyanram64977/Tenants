package com.household.auth;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
@Service
public class AuthService {
 private final UserRepository users; private final OtpRepository otps; private final PasswordEncoder encoder;
 private final JavaMailSender mail; private final JwtService jwt; private final SecureRandom random=new SecureRandom();
 private final long expiryMinutes,resendSeconds; private final String mailUsername;
 public AuthService(UserRepository users,OtpRepository otps,PasswordEncoder encoder,JavaMailSender mail,JwtService jwt,
  @Value("${app.otp.expiry-minutes:5}") long expiryMinutes,@Value("${app.otp.resend-seconds:60}") long resendSeconds,
  @Value("${spring.mail.username:}") String mailUsername){this.users=users;this.otps=otps;this.encoder=encoder;this.mail=mail;this.jwt=jwt;this.expiryMinutes=expiryMinutes;this.resendSeconds=resendSeconds;this.mailUsername=mailUsername;}
 @Transactional
 public void register(AuthDtos.RegisterRequest r){
  String email=r.email().trim().toLowerCase(Locale.ROOT), name=r.fullName().trim();
  if(!email.matches("^[a-z0-9._%+-]+@gmail\\.com$")) throw new IllegalArgumentException("Only @gmail.com addresses are allowed");
  if(users.existsByEmailIgnoreCase(email)) throw new IllegalArgumentException("Email is already registered");
  if(users.existsByFullNameIgnoreCase(name)) throw new IllegalArgumentException("Name is already registered");
  if(mailUsername==null||mailUsername.isBlank()) throw new IllegalStateException("Email service is not configured. Set MAIL_USERNAME and MAIL_APP_PASSWORD.");
  User user=new User(name,email,encoder.encode(r.password())); users.save(user);
  String code=String.format("%06d",random.nextInt(1_000_000));
  otps.save(new OtpRecord(email,encoder.encode(code),Instant.now().plusSeconds(expiryMinutes*60)));
  SimpleMailMessage message=new SimpleMailMessage(); message.setTo(email); message.setSubject("Household Expense - Email verification");
  message.setText("Your verification code is "+code+". It expires in "+expiryMinutes+" minutes. Do not share this code.");
  mail.send(message);
 }
 @Transactional(noRollbackFor = IllegalArgumentException.class)
 public void verify(AuthDtos.VerifyRequest r){
  String email=r.email().trim().toLowerCase(Locale.ROOT);
  User user=users.findByEmailIgnoreCase(email).orElseThrow(()->new IllegalArgumentException("Registration not found"));
  if(user.isEmailVerified()) throw new IllegalArgumentException("Email is already verified");
  OtpRecord otp=otps.findTop5ByEmailAndConsumedFalseOrderByIdDesc(email).stream().findFirst().orElseThrow(()->new IllegalArgumentException("No active OTP. Register again."));
  if(otp.getExpiresAt().isBefore(Instant.now())) throw new IllegalArgumentException("OTP has expired");
  if(otp.getAttempts()>=5) throw new IllegalArgumentException("Too many incorrect attempts");
  if(!encoder.matches(r.otp(),otp.getOtpHash())){otp.incrementAttempts();throw new IllegalArgumentException("Incorrect OTP");}
  otp.consume();user.setEmailVerified(true);
 }
 public AuthDtos.TokenResponse login(AuthDtos.LoginRequest r){
  User user=users.findByEmailIgnoreCase(r.email().trim()).orElseThrow(()->new IllegalArgumentException("Invalid email or password"));
  if(!encoder.matches(r.password(),user.getPasswordHash())) throw new IllegalArgumentException("Invalid email or password");
  if(!user.isEmailVerified()) throw new IllegalArgumentException("Verify your email before logging in");
  return new AuthDtos.TokenResponse(jwt.generate(user),"Bearer",user.getId(),user.getFullName(),user.getEmail());
 }
}
