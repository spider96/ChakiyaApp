package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.dto.LoginReqDto;
import com.school.schoolMngCore.dto.LoginRespDto;
import com.school.schoolMngCore.entity.User;
import com.school.schoolMngCore.exception.UnauthorizedException;
import com.school.schoolMngCore.repository.UserRepository;
import com.school.schoolMngCore.security.CustomUserDetailsService;
import com.school.schoolMngCore.security.JwtTokenProvider;
import com.school.schoolMngCore.security.JwtUtil;
import com.school.schoolMngCore.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService customUserDetailsService;

    private final JwtUtil jwtUtil;

    @Override
    public LoginRespDto login(LoginReqDto loginRequest) {

        User user = userRepository.findByUsername(loginRequest.getUsername())
                .orElseThrow(() -> new UnauthorizedException("Invalid username or password"));

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new UnauthorizedException("Invalid username or password");
        }
        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account is disabled. Please contact administrator.");
        }
        UserDetails userDetails = customUserDetailsService.loadUserByUsername(loginRequest.getUsername());

        String token = jwtUtil.generateToken(userDetails);
        Long schoolId = null;
        if (user.getSchool() != null) {
          schoolId= user.getSchool().getSchoolId();
        }
        return new LoginRespDto(user.getName(),schoolId,user.getUsername(),token, user.getRole().name());
    }
}
