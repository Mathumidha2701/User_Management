function enableEdit(ruleId) {

    let relSpan = document.getElementById("relation-" + ruleId);
    let currentRel = relSpan.innerText;
    relSpan.innerHTML = `
        <select id="relationSelect-${ruleId}">
            <option value="OR" ${currentRel==="OR"?"selected":""}>OR</option>
            <option value="AND" ${currentRel==="AND"?"selected":""}>AND</option>
        </select>
    `;

 
    let actionsDiv = document.getElementById("actions-" + ruleId);
    let currentActions = Array.from(actionsDiv.querySelectorAll(".action-item")).map(el => el.dataset.id);

    actionsDiv.innerHTML = `
        <label><input type="checkbox" value="1" ${currentActions.includes("1")?"checked":""}> Create</label><br>
        <label><input type="checkbox" value="2" ${currentActions.includes("2")?"checked":""}> Delete</label><br>
        <label><input type="checkbox" value="3" ${currentActions.includes("3")?"checked":""}> Change_Password</label><br>
    `;


    let prDiv = document.getElementById("priorities-" + ruleId);
    let currentPriorities = Array.from(prDiv.querySelectorAll(".priority-item")).map(el => el.dataset.id);

    prDiv.innerHTML = `
        <label><input type="checkbox" value="1" ${currentPriorities.includes("1")?"checked":""}> Low</label><br>
        <label><input type="checkbox" value="2" ${currentPriorities.includes("2")?"checked":""}> Medium</label><br>
        <label><input type="checkbox" value="3" ${currentPriorities.includes("3")?"checked":""}> High</label><br>
    `;

	document.getElementById("approver1Name-" + ruleId).style.display = "none";
	    document.getElementById("approver1Select-" + ruleId).style.display = "inline";

	    document.getElementById("approver2Name-" + ruleId).style.display = "none";
	    document.getElementById("approver2Select-" + ruleId).style.display = "inline";

	    document.getElementById("executorName-" + ruleId).style.display = "none";
	    document.getElementById("executorSelect-" + ruleId).style.display = "inline";
	
    document.getElementById("editBtn-" + ruleId).style.display = "none";
    document.getElementById("saveBtn-" + ruleId).style.display = "inline";

    let form = document.querySelector(`#ruleRow-${ruleId} form`);
    form.onsubmit = function() {
      
        document.getElementById("relationInput-" + ruleId).value =
            document.getElementById("relationSelect-" + ruleId).value;

        let checkedActions = Array.from(document.querySelectorAll(`#actions-${ruleId} input:checked`))
                                 .map(cb => cb.value);
        document.getElementById("actionsInput-" + ruleId).value = checkedActions.join(",");

   
        let checkedPriorities = Array.from(document.querySelectorAll(`#priorities-${ruleId} input:checked`))
                                     .map(cb => cb.value);
        document.getElementById("prioritiesInput-" + ruleId).value = checkedPriorities.join(",");

        return true; 
    };
}
