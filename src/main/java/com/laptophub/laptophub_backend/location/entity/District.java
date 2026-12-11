package com.laptophub.laptophub_backend.location.entity;

import jakarta.persistence.*;
import lombok.Getter;
@Getter @Entity @Table(name="districts",schema="laptophub")
public class District { @Id private Short id; @Column(nullable=false,length=10) private String code; @Column(nullable=false,length=100) private String name; @Column(name="province_id",nullable=false) private Short provinceId; protected District() {} }
