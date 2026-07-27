package com.meudindin.api.finance.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "transaction_group")
public class TransactionGroupEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionGroupType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "series_status")
    private RecurrenceSeriesStatus seriesStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recurrence_rule_id")
    private RecurrenceRuleEntity recurrenceRule;

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }

    public TransactionGroupType getType() {
        return type;
    }

    public void setType(TransactionGroupType type) {
        this.type = type;
    }

    public RecurrenceSeriesStatus getSeriesStatus() {
        return seriesStatus;
    }

    public void setSeriesStatus(RecurrenceSeriesStatus seriesStatus) {
        this.seriesStatus = seriesStatus;
    }

    public RecurrenceRuleEntity getRecurrenceRule() {
        return recurrenceRule;
    }

    public void setRecurrenceRule(RecurrenceRuleEntity recurrenceRule) {
        this.recurrenceRule = recurrenceRule;
    }
}
