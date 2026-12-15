package payroll.insuranceRate;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import payroll.insuranceRate.dto.InsuranceRateRequestDTO;
import payroll.insuranceRate.dto.InsuranceRateResponseDTO;
import payroll.insuranceRate.dto.InsuranceRateSearchDTO;
import payroll.common.dto.ResultDTO;

import java.util.List;

@RestController
@RequestMapping("/api/insurance-rate")
@RequiredArgsConstructor
public class InsuranceRateController {
    private final InsuranceRateService insuranceRateService;

    @GetMapping
    public ResponseEntity<Page<InsuranceRateResponseDTO>> findInsuranceRate(@ModelAttribute InsuranceRateSearchDTO searchDTO,
                                                                            @PageableDefault(size=10) Pageable pageable){
        return ResponseEntity.ok(insuranceRateService.findInsuranceRate(searchDTO, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InsuranceRateResponseDTO> findInsuranceRateById(@PathVariable Long id){
        return ResponseEntity.ok(insuranceRateService.findInsuranceRateById(id));
    }

    @PostMapping
    public ResponseEntity<ResultDTO> insertInsuranceRate(@RequestBody @Valid InsuranceRateRequestDTO requestDTO){
        return ResponseEntity.ok(insuranceRateService.saveInsuranceRate(requestDTO));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResultDTO> updateInsuranceRate(@PathVariable Long id,
                                                         @RequestBody @Valid InsuranceRateRequestDTO requestDTO){
        return ResponseEntity.ok(insuranceRateService.updateInsuranceRate(id, requestDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResultDTO> deleteInsuranceRate(@PathVariable Long id){
        return ResponseEntity.ok(insuranceRateService.deleteInsuranceRate((id)));
    }

    @DeleteMapping
    public ResponseEntity<ResultDTO> deleteInsuranceRates(@RequestBody List<Long> ids){
        return ResponseEntity.ok(insuranceRateService.deleteSelectedInsuranceRate(ids));
    }
}
