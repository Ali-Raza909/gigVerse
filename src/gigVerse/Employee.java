package gigVerse;

import java.text.DecimalFormat;

public abstract class Employee {

    protected static final DecimalFormat MONEY = new DecimalFormat("#,##0");

    private int empNo;
    private String name;
    private String address;
    private String city;
    private double salary;
    private String jobTitle;

    protected Employee(int empNo, String name, String address, String city,
                       double salary, String jobTitle) {
        this.empNo = empNo;
        this.name = name;
        this.address = address;
        this.city = city;
        this.salary = salary;
        this.jobTitle = jobTitle;
    }


    public abstract String getCategory();

    public abstract double calculateGrossSalary();

    public abstract double calculateNetSalary();

    protected abstract String categoryDetails();
    
    public String display() {
        StringBuilder sb = new StringBuilder();
        sb.append("Category: ").append(getCategory()).append('\n');
        sb.append("Employee name: ").append(name).append('\n');
        sb.append("Job Title: ").append(jobTitle).append('\n');
        sb.append("Salary: ").append(MONEY.format(salary)).append('\n');
        sb.append(categoryDetails());
        sb.append("Gross Salary: ").append(MONEY.format(calculateGrossSalary())).append('\n');
        sb.append("Net Salary: ").append(MONEY.format(calculateNetSalary())).append('\n');
        sb.append("------------------------------------");
        return sb.toString();
    }

    // getters / setters

    public int getEmpNo() { 
    	return empNo;
    	}
    public void setEmpNo(int empNo) { this.empNo = empNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public double getSalary() { return salary; }
    public void setSalary(double salary) { this.salary = salary; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
}
