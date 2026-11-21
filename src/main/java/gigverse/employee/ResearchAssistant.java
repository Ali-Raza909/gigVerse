package gigverse.employee;

public class ResearchAssistant extends Employee {

    private double researchFund;
    private double overtime;

    public ResearchAssistant(int empNo, String name, String address, String city,
                             double salary, String jobTitle,
                             double researchFund, double overtime) {
        super(empNo, name, address, city, salary, jobTitle);
        this.researchFund = researchFund;
        this.overtime = overtime;
    }

    @Override
    public String getCategory() { return "Research Assistant"; }

    @Override
    public double calculateGrossSalary() {
        return getSalary() + researchFund + overtime;
    }

    @Override
    public double calculateNetSalary() {
        return calculateGrossSalary();
    }

    @Override
    protected String categoryDetails() {
        return "Research Fund: " + MONEY.format(researchFund) + "\n"
             + "Overtime: " + MONEY.format(overtime) + "\n";
    }

    public double getResearchFund() { return researchFund; }
    public void setResearchFund(double researchFund) { this.researchFund = researchFund; }
    public double getOvertime() { return overtime; }
    public void setOvertime(double overtime) { this.overtime = overtime; }
}
