package com.fashionstore.config;
import com.fashionstore.dao.*;
import com.fashionstore.dto.*;
import com.fashionstore.enums.StaffRole;
import com.fashionstore.model.*;
import com.fashionstore.service.*;
import com.fashionstore.util.TransactionManager;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

final class AccountChecks {
    private static final String PASSWORD="synthetic-password-for-IT-only";
    private static String email(){return UUID.randomUUID()+"@example.invalid";}
    static void permissions(TransactionManager tx,long admin){
        var auth=new AuthService(tx);var staffService=new StaffService(tx);var customerService=new CustomerService(tx);
        assertThrows(IllegalStateException.class,()->staffService.bootstrapFirstAdmin(email(),PASSWORD));
        assertThrows(IllegalArgumentException.class,()->staffService.updateRole(admin,admin,StaffRole.SALES_STAFF));
        assertThrows(IllegalArgumentException.class,()->staffService.setActive(admin,admin,false));
        String salesEmail=email();
        long sales=staffService.createStaff(admin,salesEmail,PASSWORD,StaffRole.SALES_STAFF);
        Staff before=assertInstanceOf(Staff.class,auth.login(salesEmail,PASSWORD));
        SessionUser old=new SessionUser(sales,sales,before.getRole(),before.getAuthVersion());
        assertTrue(SessionSecurity.current(old,before));
        assertThrows(SecurityException.class,()->staffService.createStaff(sales,email(),PASSWORD,StaffRole.ADMIN));
        staffService.updateRole(admin,sales,StaffRole.INVENTORY_STAFF);
        Staff changed=assertInstanceOf(Staff.class,auth.login(salesEmail,PASSWORD));
        assertFalse(SessionSecurity.current(old,changed));assertEquals(StaffRole.INVENTORY_STAFF,changed.getRole());
        staffService.updateRole(admin,sales,StaffRole.SALES_STAFF);
        assertFalse(SessionSecurity.current(old,assertInstanceOf(Staff.class,auth.login(salesEmail,PASSWORD))));
        staffService.setActive(admin,sales,false);
        assertThrows(IllegalArgumentException.class,()->auth.login(salesEmail,PASSWORD));
        staffService.setActive(admin,sales,true);
        Staff after=assertInstanceOf(Staff.class,auth.login(salesEmail,PASSWORD));
        assertFalse(SessionSecurity.current(old,after));

        String customerEmail=email();
        long buyer=auth.register(customerEmail,PASSWORD,"Thử nghiệm",null);
        Customer original=assertInstanceOf(Customer.class,auth.login(customerEmail,PASSWORD));
        CustomerSession oldBuyer=new CustomerSession(buyer,original.getEmail(),original.getFullName(),original.getAuthVersion());
        assertThrows(IllegalArgumentException.class,()->staffService.createStaff(admin,customerEmail.toUpperCase(java.util.Locale.ROOT),PASSWORD,StaffRole.ADMIN));
        assertThrows(IllegalArgumentException.class,()->auth.changePassword(buyer,"incorrect",PASSWORD+"-new"));
        auth.changePassword(buyer,PASSWORD,PASSWORD+"-new");
        assertThrows(IllegalArgumentException.class,()->auth.login(customerEmail,PASSWORD));
        Customer newBuyer=assertInstanceOf(Customer.class,auth.login(customerEmail,PASSWORD+"-new"));
        assertFalse(SessionSecurity.current(oldBuyer,newBuyer));
        CustomerSession latest=new CustomerSession(buyer,newBuyer.getEmail(),newBuyer.getFullName(),newBuyer.getAuthVersion());
        customerService.setActive(admin,buyer,false);
        assertThrows(IllegalArgumentException.class,()->auth.login(customerEmail,PASSWORD+"-new"));
        customerService.setActive(admin,buyer,true);
        assertFalse(SessionSecurity.current(latest,assertInstanceOf(Customer.class,auth.login(customerEmail,PASSWORD+"-new"))));
    }

    static void addresses(TransactionManager tx) throws Exception {
        var auth=new AuthService(tx);var profile=new CustomerService(tx);var service=new AddressService(tx);
        long first=auth.register(email(),PASSWORD,"Customer A",null);
        long second=auth.register(email(),PASSWORD,"Customer B",null);
        profile.updateProfile(first,"  Nguyễn Văn A ","+84 901 234 567");
        assertEquals("Nguyễn Văn A",profile.getCustomer(first).getFullName());
        assertEquals("+84 901 234 567",profile.getCustomer(first).getPhone());
        long a=service.addAddress(first,address("One",false));
        long b=service.addAddress(first,address("Two",false));
        assertTrue(service.getAddress(first,a).isDefault());
        assertFalse(service.getAddress(first,b).isDefault());
        assertThrows(IllegalArgumentException.class,()->service.getAddress(second,a));
        assertThrows(IllegalArgumentException.class,()->service.setDefaultAddress(second,a));
        assertThrows(IllegalArgumentException.class,()->service.deleteAddress(second,a));
        Address foreign=address("Wrong",true);foreign.setId(a);
        assertThrows(IllegalArgumentException.class,()->service.updateAddress(second,foreign));
        assertEquals("One",service.getAddress(first,a).getStreet());
        service.setDefaultAddress(first,b);
        assertTrue(service.getAddress(first,b).isDefault());
        assertFalse(service.getAddress(first,a).isDefault());

        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch ready=new CountDownLatch(2);
        try {
            Future<?> one=pool.submit(()->{start(ready);service.setDefaultAddress(first,a);});
            Future<?> two=pool.submit(()->{start(ready);service.setDefaultAddress(first,b);});
            one.get(20,TimeUnit.SECONDS);two.get(20,TimeUnit.SECONDS);
        }finally{pool.shutdownNow();}
        assertEquals(1,service.getAddresses(first).stream().filter(Address::isDefault).count());
        service.deleteAddress(first,a);service.deleteAddress(first,b);assertTrue(service.getAddresses(first).isEmpty());
    }
    private static Address address(String street,boolean primary){
        var a=new Address();a.setStreet(street);a.setWard("Ward");a.setCity("City");a.setDefault(primary);return a;
    }
    private static void start(CountDownLatch latch){
        latch.countDown();
        try{if(!latch.await(10,TimeUnit.SECONDS))throw new IllegalStateException("Concurrent fixture timed out");}
        catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}
    }
}
