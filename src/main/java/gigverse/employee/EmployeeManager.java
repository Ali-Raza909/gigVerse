package gigverse.employee;

import java.util.ArrayList;
import java.util.List;


public class EmployeeManager {

    private final List<Employee> employees = new ArrayList<>();

    public void add(Employee e) { employees.add(e); }

    public String report() {
        return employees.stream().map(Employee::display)
                .collect(java.util.stream.Collectors.joining(System.lineSeparator()));
    }

    public void displayAll() {
        for (Employee e : employees) {
            System.out.println(e.display());
        }
    }

    public double totalNetSalary() {
        double total = 0;
        for (Employee e : employees) {
            total += e.calculateNetSalary();   // dynamic dispatch
        }
        return total;
    }

    public void loadSampleData() {
        add(new Faculty(1, "Umar Ali", "House 12, Street 4", "Islamabad", 450_000,
                "Professor", 50_000, 95_000, 10_000, 0));
        add(new Faculty(2, "Muhammad Ahmad", "House 7, Block B", "Islamabad", 380_000,
                "Associate Professor", 38_000, 120_000, 8_000, 25_000)); // 120,000 is capped to 115,000
        add(new Faculty(3, "Sana Tariq", "Flat 3, Sector F-10", "Islamabad", 300_000,
                "Assistant Professor", 25_000, 80_000, 6_000, 15_000));
        add(new Faculty(4, "Hira Khan", "House 21, Street 9", "Rawalpindi", 250_000,
                "Lecturer", 18_000, 60_000, 5_000, 10_000));

        add(new Staff(5, "Bilal Hussain", "House 5, Block C", "Islamabad", 120_000,
                "Registrar Officer", 9_000, 70_000, 4_000, 50_000)); // 50,000 is capped to 40,000
        add(new Staff(6, "Ayesha Malik", "House 15, Sector G-9", "Islamabad", 100_000,
                "Lab Technician", 6_000, 50_000, 3_500, 30_000));

        add(new ResearchAssistant(7, "Zain Abbas", "Hostel 2, Room 14", "Islamabad", 60_000,
                "Research Assistant", 20_000, 8_000));
        add(new ResearchAssistant(8, "Maryam Noor", "House 9, Street 2", "Rawalpindi", 55_000,
                "Research Assistant", 15_000, 5_000));
        add(new ResearchAssistant(9, "Hamza Sheikh", "Hostel 1, Room 3", "Islamabad", 50_000,
                "Research Assistant", 12_000, 6_500));
    }
}
