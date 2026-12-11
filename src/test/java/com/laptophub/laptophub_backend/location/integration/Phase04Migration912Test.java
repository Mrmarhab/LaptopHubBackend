package com.laptophub.laptophub_backend.location.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;
@Testcontainers class Phase04Migration912Test {
 @Container static final PostgreSQLContainer DB=new PostgreSQLContainer("postgres:17-alpine").withDatabaseName("laptophub_912_test").withUsername("test_user").withPassword("test_password");
 private static Connection connect() throws SQLException{return DriverManager.getConnection(DB.getJdbcUrl(),DB.getUsername(),DB.getPassword());}
 @BeforeAll static void migrate() throws SQLException {try(var c=connect();var s=c.createStatement()){try(var r=s.executeQuery("SELECT current_database()")){assertTrue(r.next());assertEquals("laptophub_912_test",r.getString(1));}s.execute("CREATE SCHEMA IF NOT EXISTS laptophub");}Flyway.configure().dataSource(DB.getJdbcUrl(),DB.getUsername(),DB.getPassword()).locations("classpath:db/migration").schemas("laptophub").defaultSchema("laptophub").createSchemas(false).cleanDisabled(true).target("12").load().migrate();}
 private long count(String sql)throws SQLException{try(var c=connect();var s=c.createStatement();var r=s.executeQuery(sql)){assertTrue(r.next());return r.getLong(1);}}
 @Test void provinces()throws SQLException{assertEquals(9,count("SELECT count(*) FROM laptophub.provinces"));}
 @Test void districts()throws SQLException{assertEquals(25,count("SELECT count(*) FROM laptophub.districts"));}
 @Test void migrations()throws SQLException{assertEquals(4,count("SELECT count(*) FROM laptophub.flyway_schema_history WHERE version IN ('9','10','11','12') AND success"));}
 @Test void districtFk()throws SQLException{try(var c=connect();var s=c.createStatement()){assertEquals("23503",assertThrows(SQLException.class,()->s.executeUpdate("INSERT INTO laptophub.districts VALUES (99,99,'TEST','Test')")).getSQLState());}}
 @Test void uniqueCode()throws SQLException{try(var c=connect();var s=c.createStatement()){assertEquals("23505",assertThrows(SQLException.class,()->s.executeUpdate("INSERT INTO laptophub.provinces VALUES (99,'WP','Test')")).getSQLState());}}
 private java.util.UUID account() throws SQLException {
  var id=java.util.UUID.randomUUID();
  try(var c=connect();var p=c.prepareStatement("INSERT INTO laptophub.user_accounts(id,email,password_hash,role,enabled,credential_version,created_at,updated_at,version) VALUES (?,?,?,'CUSTOMER',true,0,now(),now(),0)")){
   p.setObject(1,id);p.setString(2,id+"@example.com");p.setString(3,new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(10).encode("TestPassword@2026"));p.executeUpdate();
  }return id;
 }
 private void address(java.util.UUID account,short district,boolean defaultAddress) throws SQLException {
  try(var c=connect();var p=c.prepareStatement("INSERT INTO laptophub.addresses(id,user_account_id,district_id,label,recipient_name,contact_phone,address_line_1,city,postal_code,is_default,created_at,updated_at,version) VALUES (?,?,?,'HOME','Test User','+94771234567','Road','Colombo','00100',?,now(),now(),0)")){
   p.setObject(1,java.util.UUID.randomUUID());p.setObject(2,account);p.setShort(3,district);p.setBoolean(4,defaultAddress);p.executeUpdate();
  }
 }
 @Test void oneDefault()throws SQLException{var account=account();address(account,(short)1,true);assertEquals("23505",assertThrows(SQLException.class,()->address(account,(short)2,true)).getSQLState());assertDoesNotThrow(()->address(account,(short)2,false));}
 @Test void invalidDistrict()throws SQLException{var account=account();assertEquals("23503",assertThrows(SQLException.class,()->address(account,(short)99,false)).getSQLState());}
 @Test void invalidAccount()throws SQLException{assertEquals("23503",assertThrows(SQLException.class,()->address(java.util.UUID.randomUUID(),(short)1,false)).getSQLState());}
}
