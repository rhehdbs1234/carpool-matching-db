// Vehicle.java — 담당: 여윤성
package carpool.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 차량 (좌석수 2~15, 운전석 포함). */
public class Vehicle {
    private String plate;
    private String model;
    private String color;
    private String memberId;
    private int seats;
    private LocalDateTime registrationDate;

    public Vehicle() {}

    public String getPlate() { return plate; }
    public void setPlate(String plate) { this.plate = plate; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public int getSeats() { return seats; }
    public void setSeats(int seats) { this.seats = seats; }

    public LocalDateTime getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(LocalDateTime registrationDate) { this.registrationDate = registrationDate; }

}
