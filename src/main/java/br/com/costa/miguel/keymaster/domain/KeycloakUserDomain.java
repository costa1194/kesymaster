package br.com.costa.miguel.keymaster.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class KeycloakUserDomain {

    private String id;
    private String username;
    private String email;
    private Boolean enabled;
    private String firstName;
    private String lastName;
}
