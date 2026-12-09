
package BhashaSahay.service;

import BhashaSahay.dto.UserRegistrationRequest;
import BhashaSahay.dto.UserResponse;
import BhashaSahay.entity.AppUser;
import BhashaSahay.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse registerUser(UserRegistrationRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists."
            );
        }

        AppUser user = new AppUser();

        user.setFullName(request.getFullName().trim());
        user.setEmail(email);

        // Never save the original password.
        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );

        user.setPhoneNumber(request.getPhoneNumber());
        user.setPreferredLanguage(
                request.getPreferredLanguage() == null ||
                        request.getPreferredLanguage().isBlank()
                        ? "English"
                        : request.getPreferredLanguage().trim()
        );

        user.setState(
                request.getState() == null ||
                        request.getState().isBlank()
                        ? "Telangana"
                        : request.getState().trim()
        );

        user.setDistrict(request.getDistrict());

        AppUser savedUser = userRepository.save(user);

        return convertToResponse(savedUser);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {

        AppUser user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found with ID: " + id
                ));

        return convertToResponse(user);
    }

    private UserResponse convertToResponse(AppUser user) {

        UserResponse response = new UserResponse();

        response.setId(user.getId());
        response.setFullName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setPhoneNumber(user.getPhoneNumber());
        response.setDateOfBirth(user.getDateOfBirth());
        response.setGender(user.getGender());
        response.setState(user.getState());
        response.setDistrict(user.getDistrict());
        response.setPreferredLanguage(user.getPreferredLanguage());
        response.setAnnualIncome(user.getAnnualIncome());
        response.setOccupation(user.getOccupation());
        response.setActive(user.isActive());
        response.setCreatedAt(user.getCreatedAt());

        return response;
    }
}
