RailEase – Seamless Railway Reservation System

RailEase is a Java-based railway reservation and management application developed as part of the CS1207 – Object Oriented Programming Lab at NIT Warangal.

The project focuses on a segment-based railway reservation mechanism that improves seat utilization by allowing passengers to travel between stations using different available seats across consecutive segments of the same train route.

Key Features

- Station Management: Add, update, view and remove railway stations.
- Route Management: Create railway routes using ordered sequences of stations.
- Segment Management: Automatically divide routes into consecutive station-to-station segments.
- Train Management: Manage trains, their routes, departure times, speed and seat capacity.
- Passenger Management: Maintain passenger information.
- Train Search: Search for trains between selected source and destination stations.
- Travel Time Calculation: Calculate journey duration and estimated arrival times using route distances and train speeds.
- Coach and Seat Management: Organize coaches and seats for individual trains.
- Segment-wise Seat Allocation: Track seat availability independently across different route segments.
- Reservation Management: Manage passenger reservations and seat allocations.

What Makes RailEase Different?

Segment-Based Reservation

The central idea behind RailEase is its segment-based seat allocation mechanism.

Consider a train travelling through the route:

"A → B → C → D"

Suppose no single seat is available for the entire journey from A to D. However, different seats may be available for different portions of the route.

RailEase is designed to identify available consecutive journey segments and combine their seat allocations into a single passenger journey.

For example:

Journey Segment| Allocated Seat
A → C| Seat 12
C → D| Seat 27

This approach enables passengers to complete their journey on the same train while making better use of available seats across non-overlapping route segments.

Technology Stack

- Programming Language: Java
- GUI: Java Swing
- Database: SQLite
- Database Connectivity: JDBC
- Development Environment: Visual Studio Code

Project Architecture

The application follows an object-oriented design with separate classes responsible for railway entities, database operations, management logic and user interface components.

Major components include:

- Models – Train, Station, Route, Coach, Seat, Passenger and Reservation.
- Data Access Objects (DAO) – Database operations for application entities.
- Managers – Application and business logic.
- GUI – Desktop interface for railway administration and passenger operations.
- Database Layer – SQLite-based data persistence.

Getting Started

Prerequisites

- Java Development Kit (JDK)
- SQLite JDBC driver

Clone the Repository

git clone https://github.com/YOUR_USERNAME/RailEase.git
cd RailEase

Running the Application

Build and execution instructions will be maintained here alongside the verified project configuration.


## Application Screenshots

![Dashboard](screenshots/dashboard.png)

![Train Management](screenshots/manage_trains.png)

![Route Management](screenshots/manage_routes.png)

![Station Management](screenshots/manage_stations.png)

![Coach Management](screenshots/manage_coaches.png)

Project Information

- Course: CS1207 – Object Oriented Programming Lab
- Project: RailEase – Seamless Railway Reservation System
- Project Version: 1.0

Team Members

This project was collaboratively developed by four team members.

1. Maram Rajavarshith Reddy
2. Ganne Yashwanth
3. Shada Ruthvik Reddy
4. Ruppa Chiranjeevi

Scope and Limitations

RailEase is an academic project developed to demonstrate object-oriented programming and railway reservation concepts.

The current project scope does not include:

- Integration with external railway reservation systems.
- Online payment gateways.
- Payment and refund processing.
- Integration with third-party railway services.

Acknowledgements : 

Developed as part of the CS1207 Object Oriented Programming Lab.