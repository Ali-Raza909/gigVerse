package gigVerse;

public class EmployeeDemo {
    public static void main(String[] args) {
        EmployeeManager manager = new EmployeeManager();
        manager.loadSampleData();
        manager.displayAll();
        System.out.println("Total net salary of all employees: "
                + String.format("%,.0f", manager.totalNetSalary()));
    }
}
