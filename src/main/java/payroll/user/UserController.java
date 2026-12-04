package payroll.user;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import payroll.common.dto.ResultDTO;
import payroll.common.security.CustomUserDetails;
import payroll.user.dto.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;

    @GetMapping
    public ResponseEntity<Page<UserResponseDTO>> getUser(@ModelAttribute UserSearchDTO searchDTO,
                                                        @PageableDefault(size=10) Pageable pageable){
        return ResponseEntity.ok(userService.findUser(searchDTO, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id){
        return ResponseEntity.ok(userService.findUserById(id));
    }

    @PostMapping
    public ResponseEntity<ResultDTO> insertUser(@RequestBody @Valid UserRequestDTO requestDTO){
        return ResponseEntity.ok(userService.createUser(requestDTO));
    }

    @PutMapping("/resetPw/{id}")
    public ResponseEntity<ResultDTO> resetPw(@PathVariable Long id){
        return ResponseEntity.ok(userService.resetUserPw(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResultDTO> deleteUser(@PathVariable Long id){
        return ResponseEntity.ok(userService.deleteUser(id));
    }

    @DeleteMapping
    public ResponseEntity<ResultDTO> deleteSelectedUser(@RequestBody List<Long> ids){
        return ResponseEntity.ok(userService.deleteSelectedUser(ids));
    }

    @PutMapping("/unlock")
    public ResponseEntity<ResultDTO> unlockUser(@RequestBody List<Long> ids){
        return ResponseEntity.ok(userService.unlockedSelectedUser(ids));
    }

    @GetMapping("/account")
    public ResponseEntity<UserResponseDTO> findMyAccount(@AuthenticationPrincipal CustomUserDetails userDetails){
        String userId = userDetails.getUsername();

        return ResponseEntity.ok(userService.findMyAccount(userId));
    }

    @PutMapping("/account/name")
    public ResponseEntity<ResultDTO> updateUserName(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                    @RequestBody @Valid AccountRequestDTO requestDTO){
        return ResponseEntity.ok(userService.updateUserName(userDetails.getUsername(), requestDTO));
    }

    @PutMapping("/account/password")
    public ResponseEntity<ResultDTO> updatePassword(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                    @RequestBody @Valid PasswordRequestDTO requestDTO){
        return ResponseEntity.ok(userService.updatePassword(userDetails.getUsername(), requestDTO));
    }
}
