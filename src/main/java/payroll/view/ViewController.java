package payroll.view;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import payroll.repository.UserRepository;

@Controller
@RequiredArgsConstructor
public class ViewController {
    private final UserRepository userRepository;

    @GetMapping
    public String toEmp() {
        return "emp";
    }

    @GetMapping("/emp")
    public String emp() {
        return "emp";
    }

    @GetMapping("/dept")
    public String dept() {
        return "dept";
    }

    @GetMapping("/attendance")
    public String attendance(){
        return "attendance";
    }

    @GetMapping("/work")
    public String work(){
        return "work";
    }

    @GetMapping("/insurance")
    public String insurance(){
        return "insurance";
    }

    @GetMapping("/salary")
    public String salary() {
        return "salary";
    }

    @GetMapping("/leave")
    public String leave(){
        return "leave";
    }

    @GetMapping("/payroll")
    public String payroll(){
        return "payroll";
    }

    @GetMapping("/payslip")
    public String payslip(){
        return "payslip";
    }

    @GetMapping("/preview-payslip/{id}")
    public String payslipPdf() {
        return "preview-payslip";
    }

    @GetMapping("/login")
    public String login() {
        if(userRepository.count() == 0){
            return "redirect:/setup";
        }
        return "login";
    }

    @GetMapping("/setup")
    public String setup() {
        if(userRepository.count() > 0){
            return "redirect:/login";
        }

        return "setup";
    }

    @GetMapping("/user")
    public String user() {
        return "/user";
    }
}
