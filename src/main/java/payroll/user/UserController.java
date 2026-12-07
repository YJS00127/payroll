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

    @GetMapping("/history")
    public ResponseEntity<Page<UserHistoryResponseDTO>> getUserHistory(@ModelAttribute UserHistorySearchDTO searchDTO,
                                                                       @PageableDefault(size=10) Pageable pageable){
        return ResponseEntity.ok(userService.findUserHistory(searchDTO, pageable));
    }

    @GetMapping("/login-history")
    public ResponseEntity<Page<LoginHistoryResponseDTO>> getLoginHistory(@ModelAttribute LoginHistorySearchDTO searchDTO,
                                                                         @PageableDefault(size=10) Pageable pageable){
        return ResponseEntity.ok(userService.findLoginHistory(searchDTO, pageable));
    }

    @GetMapping("/account/role")
    public String findMyRole(@AuthenticationPrincipal CustomUserDetails userDetails){
        return userDetails.getRole();
    }

    @PostMapping
    public ResponseEntity<ResultDTO> insertUser(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                @RequestBody @Valid UserRequestDTO requestDTO){
        return ResponseEntity.ok(userService.createUser(userDetails, requestDTO));
    }

    @PutMapping("/resetPw/{id}")
    public ResponseEntity<ResultDTO> resetPw(@AuthenticationPrincipal CustomUserDetails userDetails,
                                             @PathVariable Long id){
        return ResponseEntity.ok(userService.resetUserPw(userDetails, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResultDTO> deleteUser(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                @PathVariable Long id){
        return ResponseEntity.ok(userService.deleteUser(userDetails, id));
    }

    @DeleteMapping
    public ResponseEntity<ResultDTO> deleteSelectedUser(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                        @RequestBody List<Long> ids){
        return ResponseEntity.ok(userService.deleteSelectedUser(userDetails, ids));
    }

    @PutMapping("/unlock")
    public ResponseEntity<ResultDTO> unlockUser(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                @RequestBody List<Long> ids){
        return ResponseEntity.ok(userService.unlockedSelectedUser(userDetails, ids));
    }

    @GetMapping("/account")
    public ResponseEntity<UserResponseDTO> findMyAccount(@AuthenticationPrincipal CustomUserDetails userDetails){
        String userId = userDetails.getUsername();

        return ResponseEntity.ok(userService.findMyAccount(userId));
    }

    @PutMapping("/account/name")
    public ResponseEntity<ResultDTO> updateUserName(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                    @RequestBody @Valid AccountRequestDTO requestDTO){
        return ResponseEntity.ok(userService.updateUserName(userDetails, requestDTO));
    }

    @PutMapping("/account/password")
    public ResponseEntity<ResultDTO> updatePassword(@AuthenticationPrincipal CustomUserDetails userDetails,
                                                    @RequestBody @Valid PasswordRequestDTO requestDTO){
        return ResponseEntity.ok(userService.updatePassword(userDetails, requestDTO));
    }
}
