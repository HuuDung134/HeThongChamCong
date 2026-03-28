package com.rs.doanmonhoc.config;

import com.rs.doanmonhoc.model.Department;
import com.rs.doanmonhoc.model.Employee;
import com.rs.doanmonhoc.model.EmployeeStatus;
import com.rs.doanmonhoc.model.LeaveType;
import com.rs.doanmonhoc.repository.DepartmentRepository;
import com.rs.doanmonhoc.repository.EmployeeRepository;
import com.rs.doanmonhoc.repository.LeaveTypeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seed(
            DepartmentRepository departmentRepository,
            LeaveTypeRepository leaveTypeRepository,
            EmployeeRepository employeeRepository) {
        return args -> {
            if (departmentRepository.count() > 0) {
                return;
            }
            Department dept = new Department();
            dept.setName("Phòng Kỹ thuật");
            dept.setDescription("Demo");
            departmentRepository.save(dept);

            seedLeaveType(leaveTypeRepository, "Phép năm", 12, true, 1.0);
            seedLeaveType(leaveTypeRepository, "Nghỉ ốm", 30, false, 0.0);
            seedLeaveType(leaveTypeRepository, "Việc riêng", 3, true, 1.0);
            seedLeaveType(leaveTypeRepository, "Nghỉ không lương", null, false, 0.0);

            Employee emp = new Employee();
            emp.setEmployeeCode("NV001");
            emp.setFullName("Nguyễn Văn A");
            emp.setEmail("a@company.local");
            emp.setDepartment(dept);
            emp.setNfcUid("04AABBCCDD");
            emp.setFaceTemplate("[0.5,0.5,0.5,0.5]");
            emp.setStatus(EmployeeStatus.ACTIVE);
            employeeRepository.save(emp);
        };
    }

    private static void seedLeaveType(
            LeaveTypeRepository leaveTypeRepository,
            String name,
            Integer maxDaysPerYear,
            boolean paid,
            double payPercentage) {
        LeaveType t = new LeaveType();
        t.setName(name);
        t.setMaxDaysPerYear(maxDaysPerYear);
        t.setPaid(paid);
        t.setPayPercentage(payPercentage);
        leaveTypeRepository.save(t);
    }
}
