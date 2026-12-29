document.addEventListener("DOMContentLoaded", function () {

    if (window.lucide) {
        window.lucide.createIcons();
    }

    const menuToggle = document.getElementById("menuToggle");
    const sidebar = document.getElementById("sidebar");
    const overlay = document.getElementById("overlay");

    function closeSidebar() {
        if (!sidebar || !overlay) return;
        sidebar.classList.add("-translate-x-full");
        overlay.classList.add("hidden");
    }

    function openSidebar() {
        if (!sidebar || !overlay) return;
        sidebar.classList.remove("-translate-x-full");
        overlay.classList.remove("hidden");
    }

    if (menuToggle && sidebar && overlay) {
        menuToggle.addEventListener("click", function () {
            const isClosed = sidebar.classList.contains("-translate-x-full");
            if (isClosed) {
                openSidebar();
            } else {
                closeSidebar();
            }
        });

        overlay.addEventListener("click", closeSidebar);
    }

    const chartCanvas = document.getElementById("revenueChart");

    if (chartCanvas && window.Chart) {
        new Chart(chartCanvas, {
            type: "line",
            data: {
                labels: ["Jan", "Feb", "Mar", "Apr", "May", "Jun",
                         "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"],
                datasets: [{
                    label: "Revenue",
                    data: [28, 32, 30, 38, 35, 42, 39, 45, 41, 48, 46, 52],
                    borderColor: "#B7F36B",
                    backgroundColor: "rgba(183, 243, 107, 0.10)",
                    borderWidth: 2,
                    fill: true,
                    tension: 0.4,
                    pointRadius: 3,
                    pointHoverRadius: 5,
                    pointBackgroundColor: "#B7F36B"
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: { display: false },
                    tooltip: {
                        backgroundColor: "#202923",
                        titleColor: "#FFFFFF",
                        bodyColor: "#B7F36B",
                        borderColor: "#39443B",
                        borderWidth: 1,
                        displayColors: false
                    }
                },
                scales: {
                    x: {
                        grid: { display: false },
                        ticks: { color: "#929D95" },
                        border: { display: false }
                    },
                    y: {
                        beginAtZero: true,
                        grid: { color: "rgba(146, 157, 149, 0.12)" },
                        ticks: {
                            color: "#929D95",
                            callback: function (value) {
                                return "Rp " + value + "M";
                            }
                        },
                        border: { display: false }
                    }
                }
            }
        });
    }
});
