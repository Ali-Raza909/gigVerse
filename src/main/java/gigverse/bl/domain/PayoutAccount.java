package gigverse.bl.domain;

public class PayoutAccount {

    private final String accountRef;
    private final String accountTitle;
    private final String provider;

    PayoutAccount(String accountRef, String accountTitle, String provider) {
        this.accountRef = accountRef;
        this.accountTitle = accountTitle;
        this.provider = provider;
    }

    public static PayoutAccount restore(String accountRef, String accountTitle, String provider) {
        return new PayoutAccount(accountRef, accountTitle, provider);
    }

    public String getAccountRef() {
        return accountRef;
    }

    public String getMaskedAccountRef() {
        if (accountRef == null || accountRef.isBlank()) {
            return "****";
        }
        String trimmed = accountRef.trim();
        if (trimmed.length() <= 4) {
            return "****" + trimmed;
        }
        return "****" + trimmed.substring(trimmed.length() - 4);
    }

    public String getAccountTitle() {
        return accountTitle;
    }

    public String getProvider() {
        return provider;
    }
}
