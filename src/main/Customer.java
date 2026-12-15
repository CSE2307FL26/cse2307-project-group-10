package main;

public class Customer {
    private final int id;
    private final String name;

    public Customer(int id, String name){
        if(name == null || name.trim().isEmpty()){
            throw new IllegalArgumentException("Customer name cannot be blank");
        }
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
