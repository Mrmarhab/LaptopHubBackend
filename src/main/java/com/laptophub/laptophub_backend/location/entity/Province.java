package com.laptophub.laptophub_backend.location.entity;

import jakarta.persistence.*;
import lombok.Getter;
@Getter @Entity @Table(name="provinces",schema="laptophub")
public class Province { @Id private Short id; @Column(nullable=false,length=10) private String code; @Column(nullable=false,length=100) private String name;  protected Province() {} }
