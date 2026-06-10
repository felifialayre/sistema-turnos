package ar.uba.fi.ingsoft1.product_example.employee.factory;

import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeRepository;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import org.springframework.stereotype.Component;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class EmployeeAvailabilityFactory {

    public List<EmployeeAvailabilityConfig> createDefaultWeeklyAvailability(Employee employee) {
        List<EmployeeAvailabilityConfig> configs = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            boolean isWeekend = (i == 6 || i == 7);
            configs.add(new EmployeeAvailabilityConfig(
                    null,
                    employee,
                    i,
                    !isWeekend,
                    LocalTime.of(9, 0),
                    LocalTime.of(18, 0),
                    false,
                    null,
                    null
            ));
        }
        return configs;
    }
}