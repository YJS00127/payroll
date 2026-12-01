//package payroll.security;
//
//import org.springframework.security.core.GrantedAuthority;
//import org.springframework.security.core.authority.SimpleGrantedAuthority;
//import org.springframework.security.core.userdetails.UserDetails;
//import org.springframework.security.core.CredentialsContainer;
//import payroll.entity.User;
//
//import java.time.LocalDateTime;
//import java.util.Collection;
//import java.util.List;
//
//public class CustomUserDetails implements UserDetails, CredentialsContainer {
//    private String userId;
//    private String password;
//    private String role;
//    private int loginFailCount;
//    private LocalDateTime lockedUntil;
//    private String deleteYn;
//
//    public CustomUserDetails(User user){
//        this.userId = user.getUserId();
//        this.password = user.getPassword();
//        this.role = user.getRole().name();
//        this.loginFailCount = user.getLoginFailCount();
//        this.lockedUntil = user.getLockedUntil();
//        this.deleteYn = user.getDeleteYn();
//    }
//
//    @Override
//    public String getUsername(){
//        return userId;
//    }
//
//    @Override
//    public String getPassword(){
//        return password;
//    }
//
//    @Override
//    public Collection<GrantedAuthority> getAuthorities(){
//        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
//    }
//
//    @Override
//    public boolean isAccountNonLocked() {
//
//        if (loginFailCount >= 15) {
//            return false;
//        }
//
//        return lockedUntil == null ||
//                !LocalDateTime.now().isBefore(lockedUntil);
//    }
//
//    @Override
//    public boolean isEnabled() {
//        return "N".equals(deleteYn);
//    }
//
//    @Override
//    public void eraseCredentials() {
//        this.password = null;
//    }
//
//}
