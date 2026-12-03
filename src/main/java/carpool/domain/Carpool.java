// Carpool.java — 담당: 여윤성
package carpool.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 카풀게시글 (모집중/마감; 잔여좌석은 계산값). */
public class Carpool {
    private long postId;
    private String departure;
    private String departureDetail;
    private String destination;
    private String destinationDetail;
    private String status;
    private String memberId;
    private String vehiclePlate;
    private LocalDateTime departureTime;
    private LocalDateTime createdAt;
    private int capacity;
    private int fare;

    public Carpool() {}

    public long getPostId() { return postId; }
    public void setPostId(long postId) { this.postId = postId; }

    public String getDeparture() { return departure; }
    public void setDeparture(String departure) { this.departure = departure; }

    public String getDepartureDetail() { return departureDetail; }
    public void setDepartureDetail(String departureDetail) { this.departureDetail = departureDetail; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public String getDestinationDetail() { return destinationDetail; }
    public void setDestinationDetail(String destinationDetail) { this.destinationDetail = destinationDetail; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getVehiclePlate() { return vehiclePlate; }
    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }

    public LocalDateTime getDepartureTime() { return departureTime; }
    public void setDepartureTime(LocalDateTime departureTime) { this.departureTime = departureTime; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public int getFare() { return fare; }
    public void setFare(int fare) { this.fare = fare; }

}
