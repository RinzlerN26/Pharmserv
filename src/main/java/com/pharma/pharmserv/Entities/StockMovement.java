package com.pharma.pharmserv.Entities;

import java.time.Instant;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import com.pharma.pharmserv.Enums.StockMovementType;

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

@Entity
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private MedicineBatch batch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockMovementType type;

    @Column(nullable = false)
    private int quantityChange;

    @Column(nullable = false)
    private int quantityAfter;

    private String reason;

    @Column(nullable = false)
    private Instant createdAt;

    protected StockMovement() {
    }

    public StockMovement(MedicineBatch batch, StockMovementType type, int quantityChange, String reason) {
        this.batch = batch;
        this.type = type;
        this.quantityChange = quantityChange;
        this.quantityAfter = batch.getQuantity();
        this.reason = reason;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public MedicineBatch getBatch() {
        return batch;
    }

    public StockMovementType getType() {
        return type;
    }

    public int getQuantityChange() {
        return quantityChange;
    }

    public int getQuantityAfter() {
        return quantityAfter;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}