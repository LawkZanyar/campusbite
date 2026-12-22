// M7 Kitchen Order Board (owner: Fatemeh)
// Reloads the board every 20 seconds without reloading the whole page:
// it asks the server for the HTML of the board only (GET /kitchen/fragment?date=...)
// and puts it in place of the old board.
(function () {
    var container = document.getElementById('board-container');
    var status = document.getElementById('refresh-status');
    if (!container) {
        return;
    }
    var url = container.getAttribute('data-refresh-url');

    // true when the cook has ticked orders for a bulk update: we must not wipe the ticks
    function anyTicked() {
        return document.querySelectorAll('input[name="orderIds"]:checked').length > 0;
    }

    function refresh() {
        if (anyTicked()) {
            status.textContent = 'Auto-refresh paused while orders are ticked';
            return;
        }
        fetch(url, { credentials: 'same-origin' })        // sends our session cookie
            .then(function (response) {
                if (!response.ok) {
                    throw new Error('HTTP ' + response.status);
                }
                return response.text();
            })
            .then(function (html) {
                container.innerHTML = html;
                status.textContent = 'Updated ' + new Date().toLocaleTimeString();
            })
            .catch(function () {
                status.textContent = 'Could not refresh - will try again';
            });
    }

    setInterval(refresh, 20000);                          // every 20 000 ms = 20 s
})();
