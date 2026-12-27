package com.fashionstore.cli;

import com.fashionstore.config.*;
import com.fashionstore.service.StaffService;
import com.fashionstore.util.TransactionManager;
import java.io.Console;
import java.util.Arrays;

/** Run locally from a trusted terminal after migrations; never exposed via HTTP. */
public final class AdminBootstrap {
    private AdminBootstrap(){}
    public static void main(String[] args){
        Console console=System.console();
        if(console==null||args.length!=0){
            System.err.println("Run in an interactive terminal with no arguments; set DB_* environment first.");
            System.exit(2);return;
        }
        String email=console.readLine("New ADMIN email: ");
        char[] password=console.readPassword("New password (15-128 characters): ");
        char[] confirmation=console.readPassword("Confirm password: ");
        if(password==null||confirmation==null||!Arrays.equals(password,confirmation)){
            if(password!=null)Arrays.fill(password,'\0');
            if(confirmation!=null)Arrays.fill(confirmation,'\0');
            System.err.println("Passwords do not match.");System.exit(2);return;
        }
        int exit=0;
        try {
            var dataSource=DataSourceProvider.create(AppConfig.fromEnvironment(System.getenv()));
            long id=new StaffService(new TransactionManager(dataSource)).bootstrapFirstAdmin(email,new String(password));
            System.out.println("ADMIN created, ID="+id+". Sign in normally.");
        }catch(IllegalArgumentException|IllegalStateException e){
            // No credential or SQL dump. Existing ADMIN: use the established admin workflow.
            System.err.println("Provisioning refused; verify email/password, configuration and whether ADMIN already exists.");exit=1;
        }catch(RuntimeException e){
            System.err.println("Provisioning failed; verify DB connection and migrations.");exit=1;
        }finally{Arrays.fill(password,'\0');Arrays.fill(confirmation,'\0');}
        if(exit!=0)System.exit(exit);
    }
}
