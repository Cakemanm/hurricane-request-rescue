var map = null;
var markers = [];
var routeLine = null;
var userMarker = null;

function createMap() {
    if (map !== null) {
        return;
    }

    map = L.map("map").setView([32.7765, -79.9311], 11);

    L.tileLayer(
        "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
        {
            maxZoom: 19,
            attribution: "&copy; OpenStreetMap contributors"
        }
    ).addTo(map);
}

window.showLocations = function(locations) {
    createMap();

    markers.forEach(function(marker) {
        marker.remove();
    });

    markers = [];

    var bounds = L.latLngBounds();

    locations.forEach(function(location) {
        var position = [
            location.latitude,
            location.longitude
        ];

        // Use textContent so names and addresses display as plain text.
        var popup = document.createElement("div");

        var name = document.createElement("strong");
        name.textContent = location.name;

        var address = document.createElement("div");
        address.textContent = location.address;

        popup.appendChild(name);
        popup.appendChild(address);

        var marker = L.marker(position)
            .addTo(map)
            .bindPopup(popup);

        marker.on("click", function() {
            window.javaController.routeToShelter(location.index);
        });

        markers.push(marker);
        bounds.extend(position);
    });

    if (locations.length === 1) {
        map.setView(bounds.getCenter(), 14);
    } else if (locations.length > 1) {
        map.fitBounds(bounds, { padding: [40, 40] });
    }
};

window.showUserLocation = function(latitude, longitude) {
    createMap();

    if (userMarker !== null) {
        userMarker.remove();
    }

    userMarker = L.circleMarker([latitude, longitude], {
        radius: 8,
        color: "white",
        weight: 2,
        fillColor: "#2563eb",
        fillOpacity: 1
    })
        .addTo(map)
        .bindPopup("Your saved address");
};

window.clearRoute = function() {
    if (routeLine !== null) {
        routeLine.remove();
        routeLine = null;
    }
};

window.showRoute = function(routePoints) {
    createMap();
    window.clearRoute();

    if (!routePoints || routePoints.length === 0) {
        return;
    }

    routeLine = L.polyline(routePoints, {
        color: "#2563eb",
        weight: 5
    }).addTo(map);

    map.fitBounds(
        routeLine.getBounds(),
        { padding: [40, 40] }
    );
};