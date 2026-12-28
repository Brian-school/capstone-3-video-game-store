package org.yearup.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import org.yearup.models.authentication.Authority;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "users")
@EqualsAndHashCode(exclude = "role")
public class User {
   @Getter
   @Setter
   @Id
   @GeneratedValue(strategy = GenerationType.IDENTITY)
   @Column(name = "user_id")
   private int id;

   @Getter
   @Setter
   @Column(name = "username")
   private String username;

   @Getter
   @Setter
   @JsonIgnore
   @Column(name = "hashed_password")
   private String password;

   @Column(name = "role")
   private String role;

   @Getter
   @JsonIgnore
   @Transient
   private boolean activated;

   @Getter
   @Transient
   private Set<Authority> authorities = new HashSet<>();

   @PostLoad
   private void onLoad() {
      this.activated = true;
      if (role != null) {
         this.authorities = new HashSet<>();
         String[] roles = role.split(",");
         for (String r : roles) {
            String authority = r.trim().contains("ROLE_") ? r.trim() : "ROLE_" + r.trim();
            this.authorities.add(new Authority(authority));
         }
      }
   }

   public User() {
      this.activated = true;
   }

   public User(int id, String username, String password, String authorities) {
      this.id = id;
      this.username = username;
      this.password = password;
      if(authorities != null) this.setAuthorities(authorities);
      this.activated = true;
   }

   public void setAuthorities(Set<Authority> authorities) {
      this.authorities = authorities;
   }

   public void setAuthorities(String authorities) {
      this.role = authorities;
      String[] roles = authorities.split(",");
      for(String r : roles) {
         addRole(r);
      }
   }

   public void addRole(String role)
   {
      String authority = role.trim().contains("ROLE_") ? role.trim() : "ROLE_" + role.trim();
      this.authorities.add(new Authority(authority));
   }

   @Override
   public String toString() {
      return "User{" +
              "id=" + id +
              ", username='" + username + '\'' +
              ", activated=" + activated +
              ", authorities=" + authorities +
              '}';
   }

   @JsonIgnore
   public String getRole()
   {
      if(authorities.size() > 0)
      {
         for(Authority r: authorities)
         {
            return r.getName().toUpperCase();
         }
      }

      return "ROLE_USER";
   }
}
