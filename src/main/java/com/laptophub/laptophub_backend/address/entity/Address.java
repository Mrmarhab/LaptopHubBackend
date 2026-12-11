package com.laptophub.laptophub_backend.address.entity;

import com.laptophub.laptophub_backend.entity.BaseEntity;
import com.laptophub.laptophub_backend.address.enums.AddressLabel;
import jakarta.persistence.*;
import lombok.Getter;
import java.util.*;
@Getter @Entity @Table(name="addresses",schema="laptophub")
public class Address extends BaseEntity {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="user_account_id",nullable=false,updatable=false) private UUID userAccountId;
 @Column(name="district_id",nullable=false) private Short districtId;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private AddressLabel label;
 @Column(name="recipient_name",nullable=false,length=150) private String recipientName;
 @Column(name="contact_phone",nullable=false,length=12) private String contactPhone;
 @Column(name="address_line_1",nullable=false,length=255) private String addressLine1;
 @Column(name="address_line_2",length=255) private String addressLine2;
 @Column(nullable=false,length=100) private String city;
 @Column(name="postal_code",nullable=false,length=5) private String postalCode;
 @Column(name="delivery_instructions",length=500) private String deliveryInstructions;
 @Column(name="is_default",nullable=false) private boolean defaultAddress;
 protected Address(){}
 public static Address create(UUID account,Short district,AddressLabel label,String recipient,String phone,String line1,String line2,String city,String postal,String instructions,boolean defaultAddress){Address a=new Address();a.userAccountId=Objects.requireNonNull(account);a.update(district,label,recipient,phone,line1,line2,city,postal,instructions);a.defaultAddress=defaultAddress;return a;}
 public void update(Short district,AddressLabel label,String recipient,String phone,String line1,String line2,String city,String postal,String instructions){Objects.requireNonNull(district);Objects.requireNonNull(label);if(district<=0)throw new IllegalArgumentException("Invalid district");String r=required(recipient,2,150),p=required(phone,12,12),l1=required(line1,1,255),l2=optional(line2,255),c=required(city,1,100),pc=required(postal,5,5),i=optional(instructions,500);if(!p.matches("\\+947[0-9]{8}")||!pc.matches("[0-9]{5}"))throw new IllegalArgumentException("Invalid phone or postal code");this.districtId=district;this.label=label;recipientName=r;contactPhone=p;addressLine1=l1;addressLine2=l2;this.city=c;postalCode=pc;deliveryInstructions=i;}
 private static String required(String value,int min,int max){if(value==null)throw new IllegalArgumentException("Required address field");String s=value.strip();int n=s.codePointCount(0,s.length());if(n<min||n>max||s.codePoints().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Invalid address field");return s;}
 private static String optional(String value,int max){return value==null||value.isBlank()?null:required(value,1,max);}
 public void setDefaultAddress(boolean value){defaultAddress=value;}
}
