package org.gianni.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.json.bind.annotation.JsonbProperty;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.util.UUID;

@Entity
public class QuarkusUser extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;
    public String name;
    public int age;

    @JsonbProperty("transaction_uuid")
    public UUID transactionUUID;

    @Override
    public String toString() {
        return String.format("""
                    QuarkusUser{
                        id=%s,
                        name=%s,
                        age=%s
                    }
                """, id, name, age);
    }
}
