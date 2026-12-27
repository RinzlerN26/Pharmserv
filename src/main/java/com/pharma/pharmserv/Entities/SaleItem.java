package com.pharma.pharmserv.Entities;

import java.math.BigDecimal;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class SaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Sale sale;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private MedicineBatch batch;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal purchaseRate;

    protected SaleItem() {
    }

    public SaleItem(Sale sale, MedicineBatch batch, int quantity) {
        this.sale = sale;
        this.batch = batch;
        this.quantity = quantity;
        this.purchaseRate = batch.getPurchaseRate();
    }

    public Integer getId() {
        return id;
    }

    public Sale getSale() {
        return sale;
    }

    public MedicineBatch getBatch() {
        return batch;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getPurchaseRate() {
        return purchaseRate;
    }
}