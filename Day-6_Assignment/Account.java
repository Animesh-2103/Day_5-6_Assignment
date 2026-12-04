import java.math.BigDecimal;
import java.sql.Date;

public class Account {
    private int accountId;
    private String accountHolder;
    private String email;
    private BigDecimal balance;
    private String accountType;
    private Date createdDate;

    public Account(String accountHolder, String email, BigDecimal balance, String accountType, Date createdDate) {
        this.accountHolder = accountHolder;
        this.email = email;
        this.balance = balance;
        this.accountType = accountType;
        this.createdDate = createdDate;
    }

    public Account(int accountId, String accountHolder, String email, BigDecimal balance, String accountType, Date createdDate) {
        this(accountHolder, email, balance, accountType, createdDate);
        this.accountId = accountId;
    }

    public int getAccountId() { return accountId; }
    public String getAccountHolder() { return accountHolder; }
    public String getEmail() { return email; }
    public BigDecimal getBalance() { return balance; }
    public String getAccountType() { return accountType; }
    public Date getCreatedDate() { return createdDate; }
}