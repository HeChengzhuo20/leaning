public interface DataManipulation {

    public void openDatasource();
    public void closeDatasource();
    public void search_ticket();
    public void order_ticket(String pName,String pPhoneNumber);
    public void choose_bought();
    public void load();
    public void functionChoose();
    public void search_order();
    public void delete_order();
    public void add_contact();
    public void generate_tickets();
}