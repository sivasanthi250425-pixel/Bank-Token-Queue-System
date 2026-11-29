package model;

import java.time.LocalDateTime;
import util.ValidationUtils;

public class Token {
    private int tokenId;
    private String tokenNumber;
    private int customerId;
    private String customerName;
    private String phone;
    private Integer counterId;
    private String counterName;
    private ServiceType serviceType;
    private TokenStatus status;
    private LocalDateTime issuedAt;
    private LocalDateTime completedAt;

    public Token(String tokenNumber, int customerId, ServiceType serviceType) {
        setTokenNumber(tokenNumber);
        setCustomerId(customerId);
        setServiceType(serviceType);
        this.status = TokenStatus.WAITING;
        this.issuedAt = LocalDateTime.now();
    }

    public Token(int tokenId, String tokenNumber, int customerId, String customerName, String phone,
                 Integer counterId, String counterName, ServiceType serviceType, TokenStatus status,
                 LocalDateTime issuedAt, LocalDateTime completedAt) {
        this(tokenNumber, customerId, serviceType);
        setTokenId(tokenId);
        this.customerName = customerName;
        this.phone = phone;
        this.counterId = counterId;
        this.counterName = counterName;
        this.status = status;
        this.issuedAt = issuedAt;
        this.completedAt = completedAt;
    }

    public int getTokenId() {
        return tokenId;
    }

    public void setTokenId(int tokenId) {
        this.tokenId = ValidationUtils.requirePositive(tokenId, "Token id");
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public void setTokenNumber(String tokenNumber) {
        if (ValidationUtils.isBlank(tokenNumber) || tokenNumber.trim().length() > 20) {
            throw new IllegalArgumentException("Token number must contain 1 to 20 characters.");
        }
        this.tokenNumber = tokenNumber.trim();
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = ValidationUtils.requirePositive(customerId, "Customer id");
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getCounterId() {
        return counterId;
    }

    public void setCounterId(Integer counterId) {
        this.counterId = counterId;
    }

    public String getCounterName() {
        return counterName;
    }

    public void setCounterName(String counterName) {
        this.counterName = counterName;
    }

    public ServiceType getServiceType() {
        return serviceType;
    }

    public void setServiceType(ServiceType serviceType) {
        if (serviceType == null) {
            throw new IllegalArgumentException("Service type is required.");
        }
        this.serviceType = serviceType;
    }

    public TokenStatus getStatus() {
        return status;
    }

    public void setStatus(TokenStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Token status is required.");
        }
        this.status = status;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    @Override
    public String toString() {
        return tokenNumber;
    }
}
