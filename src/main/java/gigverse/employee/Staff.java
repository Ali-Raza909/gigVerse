package gigverse.employee;

public class Staff extends Employee {

    public static final double MAX_MEDICAL_ALLOWANCE = 115_000;
    public static final double MAX_BONUS = 40_000;

    private double tax;
    private double medicalAllowance;
    private double pension;
    private double bonus;

    public Staff(int empNo, String name, String address, String city, double salary,
                 String jobTitle, double tax, double medicalAllowance,
                 double pension, double bonus) {
        super(empNo, name, address, city, salary, jobTitle);
        this.tax = tax;
        setMedicalAllowance(medicalAllowance);
        this.pension = pension;
        setBonus(bonus);
    }

    public void setMedicalAllowance(double value) {
        this.medicalAllowance = Math.min(value, MAX_MEDICAL_ALLOWANCE);
    }

    public void setBonus(double value) {
        this.bonus = Math.min(value, MAX_BONUS);
    }

    @Override
    public String getCategory() { return "Staff"; }

    @Override
    public double calculateGrossSalary() {
        return getSalary() + medicalAllowance + bonus;
    }

    @Override
    public double calculateNetSalary() {
        return calculateGrossSalary() - tax - pension;
    }

    @Override
    protected String categoryDetails() {
        return "Medical Allowance: " + MONEY.format(medicalAllowance) + "\n"
             + "Bonus: " + MONEY.format(bonus) + "\n"
             + "Tax: " + MONEY.format(tax) + "\n"
             + "Pension: " + MONEY.format(pension) + "\n";
    }

    public double getTax() { return tax; }
    public void setTax(double tax) { this.tax = tax; }
    public double getMedicalAllowance() { return medicalAllowance; }
    public double getPension() { return pension; }
    public void setPension(double pension) { this.pension = pension; }
    public double getBonus() { return bonus; }
}
