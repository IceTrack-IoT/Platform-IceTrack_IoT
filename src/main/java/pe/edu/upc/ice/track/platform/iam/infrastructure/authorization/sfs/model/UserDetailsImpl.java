package pe.edu.upc.ice.track.platform.iam.infrastructure.authorization.sfs.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;

import java.util.Collection;
import java.util.List;

/**
 * This class is responsible for providing the user details to the Spring Security framework.
 * It implements the UserDetails interface.
 */
@Getter
@EqualsAndHashCode
public class UserDetailsImpl implements UserDetails {

  private final String username;
  @JsonIgnore
  private final String password;
  private final boolean accountNonExpired;
  private final boolean accountNonLocked;
  private final boolean credentialsNonExpired;
  private final boolean enabled;
  private final Collection<? extends GrantedAuthority> authorities;

  /**
   * This constructor initializes the UserDetailsImpl object.
   * @param username The username.
   * @param password The password.
   * @param authorities The authorities.
   */
  public UserDetailsImpl(String username, String password, Collection<? extends GrantedAuthority> authorities) {
    this(username, password, authorities, true);
  }

  /**
   * This constructor initializes the UserDetailsImpl object of an account that may be suspended.
   * @param username The username.
   * @param password The password.
   * @param authorities The authorities.
   * @param enabled False while the administrator keeps the account suspended.
   */
  public UserDetailsImpl(String username, String password, Collection<? extends GrantedAuthority> authorities,
                         boolean enabled) {
    this.username = username;
    this.password = password;
    this.authorities = authorities;
    this.accountNonExpired = true;
    this.accountNonLocked = true;
    this.credentialsNonExpired = true;
    this.enabled = enabled;
  }

  /**
   * This method is responsible for building the UserDetailsImpl object from the User object.
   * @param user The user object.
   * @return The UserDetailsImpl object.
   */
  public static UserDetailsImpl build(User user) {
    var authorities = List.of(new SimpleGrantedAuthority(user.getRoleName()));
    return new UserDetailsImpl(
        user.getUsername(),
        user.getPassword(),
        authorities,
        !user.isDisabled());
  }

}
