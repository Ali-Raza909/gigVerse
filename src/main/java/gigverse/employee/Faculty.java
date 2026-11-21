package gigverse.employee;

public class Faculty extends Employee {

    public static final double MAX_MEDICAL_ALLOWANCE = 115_000;

    private double tax;
    private double medicalAllowance;
    private double pension;
    private double researchAllowance;

    public Faculty(int empNo, String name, String address, String city, double salary,
                   String jobTitle, double tax, double medicalAllowance,
                   double pension, double researchAllowance) {
        super(empNo, name, address, city, salary, jobTitle);
        this.tax = tax;
        setMedicalAllowance(medicalAllowance);
        this.pension = pension;
        this.researchAllowance = researchAllowance;
    }

    public void setMedicalAllowance(double value) {
        this.medicalAllowance = Math.min(value, MAX_MEDICAL_ALLOWANCE);
    }

    @Override
    public String getCategory() { return "Faculty"; }

    @Override
    public double calculateGrossSalary() {
        return getSalary() + medicalAllowance + researchAllowance;
    }

    @Override
    public double calculateNetSalary() {
        return calculateGrossSalary() - tax - pension;
    }

    @Override
    protected String categoryDetails() {
        return "Medical Allowance: " + MONEY.format(medicalAllowance) + "\n"
             + "Research Allowance: " + MONEY.format(researchAllowance) + "\n"
             + "Tax: " + MONEY.format(tax) + "\n"
             + "Pension: " + MONEY.format(pension) + "\n";
    }

    public double getTax() { return tax; }
    public void setTax(double tax) { this.tax = tax; }
    public double getMedicalAllowance() { return medicalAllowance; }
    public double getPension() { return pension; }
    public void setPension(double pension) { this.pension = pension; }
    public double getResearchAllowance() { return researchAllowance; }
    public void setResearchAllowance(double researchAllowance) { this.researchAllowance = researchAllowance; }
}
