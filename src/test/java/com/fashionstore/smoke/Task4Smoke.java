package com.fashionstore.smoke;
import com.fashionstore.dto.*;
import com.fashionstore.enums.StaffRole;
import com.fashionstore.model.*;
import com.fashionstore.service.*;
import com.fashionstore.util.AttemptLimiter;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

public final class Task4Smoke {
    public static void main(String[] args){run();System.out.println("PASS: session/roles/version, rate limiter, account validation");}
    public static void run(){
        Customer c=new Customer();c.setId(1);c.setEmail("c@example.invalid");c.setFullName("Customer");c.setAuthVersion(1);
        CustomerSession cs=new CustomerSession(1,c.getEmail(),c.getFullName(),1);
        check(SessionSecurity.current(cs,c));c.setActive(false);check(!SessionSecurity.current(cs,c));c.setActive(true);
        c.setAuthVersion(2);check(!SessionSecurity.current(cs,c));check(!SessionSecurity.current(new CustomerSession(1,c.getEmail(),c.getFullName()),c));
        Staff s=new Staff();s.setId(2);s.setRole(StaffRole.ADMIN);s.setAuthVersion(1);
        SessionUser ss=new SessionUser(2,2,StaffRole.ADMIN,1);check(SessionSecurity.current(ss,s));
        s.setRole(StaffRole.SALES_STAFF);check(!SessionSecurity.current(ss,s));
        s.setRole(StaffRole.ADMIN);s.setAuthVersion(2);check(!SessionSecurity.current(ss,s));
        check(!SessionSecurity.current(new SessionUser(2,3,StaffRole.ADMIN,2),s));

        AtomicLong time=new AtomicLong();var limiter=new AttemptLimiter(2,2,Duration.ofSeconds(2),time::get);
        check(limiter.allow("a"));check(limiter.allow("a"));check(!limiter.allow("a"));check(limiter.allow("b"));check(!limiter.allow("c"));
        time.set(Duration.ofSeconds(2).toNanos());check(limiter.allow("c"));check(limiter.allow("a"));
        check(AccountValidation.required("  Nguyễn Văn A  ",150,"name").equals("Nguyễn Văn A"));
        check(AccountValidation.phone("+84 901 234 567").equals("+84 901 234 567"));
        check(AccountValidation.phone(" ")==null);
        invalid(()->AccountValidation.phone("abc"));
        invalid(()->AccountValidation.phone("123"));
        invalid(()->AccountValidation.required("  ",150,"name"));
        invalid(()->AccountValidation.required("name"+(char)0+"x",150,"name"));
        invalid(()->AccountValidation.optional("too long",3,"name"));
    }
    private static void invalid(Runnable r){try{r.run();}catch(IllegalArgumentException e){return;}throw new AssertionError("Expected invalid");}
    private static void check(boolean b){if(!b)throw new AssertionError("Task 4 smoke failed");}
}
