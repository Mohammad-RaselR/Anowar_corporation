(function () {
  "use strict";

  const THEME_STORAGE_KEY = "anwar_corp_theme";

  function initThemeToggle() {
    const root = document.documentElement;
    const toggleBtn = document.getElementById("theme-toggle");

    try {
      const saved = localStorage.getItem(THEME_STORAGE_KEY);
      if (saved === "light" || saved === "dark") {
        root.setAttribute("data-theme", saved);
      }
    } catch (_) {
      /* Ignore storage restrictions */
    }

    if (!toggleBtn) {
      return;
    }

    toggleBtn.addEventListener("click", function () {
      const current = root.getAttribute("data-theme") === "dark" ? "dark" : "light";
      const next = current === "dark" ? "light" : "dark";
      root.setAttribute("data-theme", next);
      try {
        localStorage.setItem(THEME_STORAGE_KEY, next);
      } catch (_) {
        /* Ignore storage restrictions */
      }
    });
  }

  function initCopyButtons() {
    const buttons = document.querySelectorAll("[data-copy]");
    buttons.forEach(function (btn) {
      const originalText = btn.textContent;
      btn.addEventListener("click", function () {
        const value = btn.getAttribute("data-copy");
        if (!value) {
          return;
        }
        copyText(value).then(function (ok) {
          if (!ok) {
            return;
          }
          btn.textContent = "Copied";
          btn.classList.add("is-copied");
          window.setTimeout(function () {
            btn.textContent = originalText;
            btn.classList.remove("is-copied");
          }, 1500);
        });
      });
    });
  }

  function copyText(text) {
    if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
      return navigator.clipboard.writeText(text).then(
        function () {
          return true;
        },
        function () {
          return fallbackCopy(text);
        }
      );
    }
    return Promise.resolve(fallbackCopy(text));
  }

  function fallbackCopy(text) {
    try {
      const area = document.createElement("textarea");
      area.value = text;
      area.setAttribute("readonly", "");
      area.className = "sr-only";
      document.body.appendChild(area);
      area.select();
      const ok = document.execCommand("copy");
      document.body.removeChild(area);
      return ok;
    } catch (_) {
      return false;
    }
  }

  function initRegistryTabsAndFilter() {
    const tabTable = document.getElementById("tab-table");
    const tabCertificate = document.getElementById("tab-certificate");
    const panelTable = document.getElementById("panel-table");
    const panelCertificate = document.getElementById("panel-certificate");
    const filterInput = document.getElementById("registry-filter");
    const tbody = document.getElementById("registry-tbody");
    const emptyState = document.getElementById("registry-empty");

    if (tabTable && tabCertificate && panelTable && panelCertificate) {
      function selectTab(mode) {
        const showTable = mode === "table";
        tabTable.classList.toggle("is-active", showTable);
        tabTable.setAttribute("aria-selected", String(showTable));
        tabCertificate.classList.toggle("is-active", !showTable);
        tabCertificate.setAttribute("aria-selected", String(!showTable));
        panelTable.hidden = !showTable;
        panelCertificate.hidden = showTable;
        if (filterInput) {
          filterInput.disabled = !showTable;
        }
      }

      tabTable.addEventListener("click", function () {
        selectTab("table");
      });
      tabCertificate.addEventListener("click", function () {
        selectTab("certificate");
      });
    }

    if (filterInput && tbody) {
      const rows = Array.prototype.slice.call(tbody.querySelectorAll("tr"));
      filterInput.addEventListener("input", function () {
        const query = filterInput.value.trim().toLowerCase();
        let visibleCount = 0;

        rows.forEach(function (row) {
          const text = (row.getAttribute("data-filter") || row.textContent || "").toLowerCase();
          const matches = !query || text.indexOf(query) !== -1;
          row.hidden = !matches;
          if (matches) {
            visibleCount += 1;
          }
        });

        if (emptyState) {
          emptyState.hidden = visibleCount > 0;
        }
      });
    }
  }

  function initInquiryForm() {
    const form = document.getElementById("inquiry-form");
    const submitBtn = document.getElementById("submit-btn");
    const statusBox = document.getElementById("form-status");
    if (!form || !submitBtn || !statusBox) {
      return;
    }

    const fieldNames = ["name", "organization", "email", "subject", "message"];

    function clearErrors() {
      fieldNames.forEach(function (key) {
        const errEl = document.getElementById("err-" + key);
        if (errEl) {
          errEl.textContent = "";
        }
      });
      statusBox.hidden = true;
      statusBox.classList.remove("is-error");
      statusBox.textContent = "";
    }

    function showFieldErrors(fields) {
      if (!fields) {
        return;
      }
      Object.keys(fields).forEach(function (key) {
        const errEl = document.getElementById("err-" + key);
        if (errEl) {
          errEl.textContent = fields[key];
        }
      });
    }

    function renderStatus(title, detail, isError) {
      statusBox.textContent = "";
      statusBox.classList.toggle("is-error", Boolean(isError));
      const strong = document.createElement("strong");
      strong.textContent = title;
      const span = document.createElement("span");
      span.textContent = detail;
      statusBox.appendChild(strong);
      statusBox.appendChild(span);
      statusBox.hidden = false;
    }

    form.addEventListener("submit", function (event) {
      event.preventDefault();
      clearErrors();

      const payload = {
        name: form.elements.name.value.trim(),
        organization: form.elements.organization.value.trim(),
        email: form.elements.email.value.trim(),
        subject: form.elements.subject.value.trim(),
        message: form.elements.message.value.trim()
      };

      submitBtn.disabled = true;
      const originalLabel = submitBtn.textContent;
      submitBtn.textContent = "Recording...";

      fetch("/api/inquiries", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Accept": "application/json"
        },
        body: JSON.stringify(payload)
      })
        .then(function (response) {
          return response.json().then(function (data) {
            return { ok: response.ok, data: data };
          });
        })
        .then(function (result) {
          if (!result.ok) {
            showFieldErrors(result.data.fields);
            renderStatus("Submission incomplete", result.data.error || "Please verify the form fields.", true);
            return;
          }
          form.reset();
          renderStatus(
            "Inquiry logged · Reference " + result.data.referenceId,
            "Recorded by ANWAR CORPORATION server at " + result.data.receivedAt + ".",
            false
          );
        })
        .catch(function () {
          renderStatus(
            "Connection unavailable",
            "Could not reach the Java backend endpoint. Ensure the server is running or write to Ka 61/6 Nodda Dhaka, 1212 Bangladesh.",
            true
          );
        })
        .finally(function () {
          submitBtn.disabled = false;
          submitBtn.textContent = originalLabel;
        });
    });
  }

  initThemeToggle();
  initCopyButtons();
  initRegistryTabsAndFilter();
  initInquiryForm();
})();
