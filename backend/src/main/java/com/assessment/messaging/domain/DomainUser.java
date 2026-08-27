package com.assessment.messaging.domain;

import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class DomainUser {

    private Long id;

    private String userName;

    private String email;

    private LocalDateTime createdAt;

  public DomainUser(String userName, String email){
      // Add invariant tightening of the rules
      if(userName==null || userName.isEmpty() ){
          throw new IllegalArgumentException("username is empty");
      }


      this.userName = userName;
      this.email= email;
  }

  public static DomainUser reconstruct(Long id, String userName, String email, LocalDateTime createdAt){
      return new DomainUser(id,userName,email,createdAt);
  }

  private DomainUser(Long id, String userName, String email, LocalDateTime createdAt){
      this.userName= userName;
      this.id = id;
      this.email = email;
      this.createdAt= createdAt;
  }
}
