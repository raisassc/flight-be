package apap.ti._5.flight_2306165755_be.restservice;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RoleService {
    private final JwtUtils jwtUtils;

    public boolean isSuperAdmin(String token){
        return jwtUtils.getRoleFromJwtToken(token).equals("SUPERADMIN");
    }

    public boolean isCustomer(String token){
        return jwtUtils.getRoleFromJwtToken(token).equals("CUSTOMER");
    }

    public boolean isFlightAirline(String token){
        return jwtUtils.getRoleFromJwtToken(token).equals("FLIGHT_AIRLINE");
    }
}
