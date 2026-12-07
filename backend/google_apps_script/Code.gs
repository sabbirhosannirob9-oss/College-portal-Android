/**
 * DYNAMIC HSC & BMT RESULT ENGINE - GOOGLE APPS SCRIPT
 */

function doGet(e) {
  try {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const params = (e && e.parameter) ? e.parameter : {};

    if (params.action === "get_sheets") {
      const sheets = ss.getSheets().map(s => s.getName());
      return jsonResponse({ success: true, sheets: sheets });
    }

    const rollQuery = (params.roll || "").toString().trim();
    const sheetName = (params.sheet || "").toString().trim();
    const groupParam = (params.group || "").toString().trim();
    const examParam = (params.exam || "").toString().trim();

    if (!rollQuery) {
      return jsonResponse({ success: false, message: "Missing 'roll' parameter." });
    }

    let targetSheet = null;
    if (sheetName) {
      targetSheet = ss.getSheetByName(sheetName);
    } else if (groupParam && examParam) {
      const normalizedGroup = normalizeGroupPrefix(groupParam);
      targetSheet = ss.getSheetByName(normalizedGroup + "_" + examParam);
    }

    const sheetsToSearch = targetSheet ? [targetSheet] : ss.getSheets();

    for (let s = 0; s < sheetsToSearch.length; s++) {
      const sheet = sheetsToSearch[s];
      const data = sheet.getDataRange().getValues();
      if (data.length < 2) continue;

      const headers = data[0].map(h => h.toString().trim());
      const rollIdx = headers.findIndex(h => h.toLowerCase() === "roll");
      if (rollIdx === -1) continue;

      for (let r = 1; r < data.length; r++) {
        const row = data[r];
        if (row[rollIdx].toString().trim().toLowerCase() === rollQuery.toLowerCase()) {
          const resultPayload = parseStudentRow(headers, row, sheet.getName());
          return jsonResponse({ success: true, data: resultPayload });
        }
      }
    }

    return jsonResponse({
      success: false,
      message: "No result found for Roll: " + rollQuery
    });

  } catch (err) {
    return jsonResponse({ success: false, message: "Server Error: " + err.toString() });
  }
}

function parseStudentRow(headers, row, sheetName) {
  const reservedKeys = [
    "roll", "name", "group", "session",
    "total", "gpa_without_4th", "final_gpa", "gpa", "status"
  ];

  const meta = {};
  const subjects = [];

  for (let i = 0; i < headers.length; i++) {
    const rawHeader = headers[i];
    if (!rawHeader) continue;

    const lowerHeader = rawHeader.toLowerCase();
    const cellVal = (row[i] !== undefined && row[i] !== null) ? row[i].toString().trim() : "";

    if (reservedKeys.includes(lowerHeader)) {
      meta[lowerHeader] = cellVal;
    } else {
      if (cellVal === "" || cellVal === "-" || cellVal.toUpperCase() === "N/A") {
        continue;
      }

      const isOptional = /\(4th\)|\(optional\)|4th subject/i.test(rawHeader);
      const cleanSubjectName = rawHeader
        .replace(/\(4th\)|\(optional\)|4th subject/gi, "")
        .trim();

      const parsed = parseMarkAndGrade(cellVal);

      subjects.push({
        name: cleanSubjectName,
        mark: parsed.mark,
        grade: parsed.grade,
        is_optional: isOptional
      });
    }
  }

  return {
    exam_sheet: sheetName,
    roll: meta["roll"] || "",
    name: meta["name"] || "Unknown Student",
    group: meta["group"] || "",
    session: meta["session"] || "",
    total: meta["total"] || "0",
    gpa_without_4th: meta["gpa_without_4th"] || meta["gpa"] || "0.00",
    gpa: meta["final_gpa"] || meta["gpa"] || "0.00",
    status: meta["status"] || "PASSED",
    subjects: subjects
  };
}

function parseMarkAndGrade(cellVal) {
  if (cellVal.includes("|")) {
    const parts = cellVal.split("|");
    return { mark: parts[0].trim(), grade: parts[1].trim() };
  }
  const match = cellVal.match(/^(\d+(?:\.\d+)?)\s*\(([A-Za-z+\-]+)\)$/);
  if (match) {
    return { mark: match[1], grade: match[2].toUpperCase() };
  }
  const num = parseFloat(cellVal);
  if (!isNaN(num)) {
    return { mark: cellVal, grade: calculateBDGrade(num) };
  }
  return { mark: cellVal, grade: "-" };
}

function calculateBDGrade(mark) {
  if (mark >= 80) return "A+";
  if (mark >= 70) return "A";
  if (mark >= 60) return "A-";
  if (mark >= 50) return "B";
  if (mark >= 40) return "C";
  if (mark >= 33) return "D";
  return "F";
}

function normalizeGroupPrefix(group) {
  const g = group.toLowerCase();
  if (g.includes("science")) return "Science";
  if (g.includes("humanities") || g.includes("arts")) return "Arts";
  if (g.includes("business") || g.includes("commerce")) return "Commerce";
  if (g.includes("bmt")) return "BMT";
  return group;
}

function jsonResponse(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
