
#include <jni.h>
#include <windows.h>
#include <lm.h>            // NetUserAdd/Del/SetInfo, NetUserGetLocalGroups
#include <lmapibuf.h>      
#include <vector>
#include <string>
#include <algorithm>
#include "com_example_UserManagement_UserManager.h"
#pragma comment(lib, "Netapi32.lib")

static std::wstring jstringToWString(JNIEnv* env, jstring jstr) {
    if (!jstr) return L"";
    const jchar* raw = env->GetStringChars(jstr, nullptr);
    jsize len = env->GetStringLength(jstr);
    std::wstring out(reinterpret_cast<const wchar_t*>(raw), static_cast<size_t>(len));
    env->ReleaseStringChars(jstr, raw);
    return out;
}

void GetAllUsersInLocalGroup(const std::wstring& groupName,
                             std::vector<std::wstring>& users,
                             std::vector<std::wstring>& visitedGroups) {
    // Avoid infinite recursion
    if (std::find(visitedGroups.begin(), visitedGroups.end(), groupName) != visitedGroups.end())
        return;
    visitedGroups.push_back(groupName);

    LPLOCALGROUP_MEMBERS_INFO_2 pBuf = nullptr;
    DWORD entriesRead = 0, totalEntries = 0;
    DWORD_PTR resumeHandle = 0;
    NET_API_STATUS nStatus;

    do { 
        nStatus = NetLocalGroupGetMembers(
            NULL, // local computer
            groupName.c_str(),
            2,    // level: includes SID and account type
            (LPBYTE*)&pBuf,
            MAX_PREFERRED_LENGTH,
            &entriesRead,
            &totalEntries,
            &resumeHandle
        );

        if ((nStatus == NERR_Success || nStatus == ERROR_MORE_DATA) && pBuf != nullptr) {
            for (DWORD i = 0; i < entriesRead; i++) {
                LOCALGROUP_MEMBERS_INFO_2& m = pBuf[i];

                if (m.lgrmi2_sidusage == SidTypeUser) {
                    // Add username
                    users.push_back(m.lgrmi2_domainandname);
                }
                else if (m.lgrmi2_sidusage == SidTypeGroup || m.lgrmi2_sidusage == SidTypeAlias) {
                   // Convert SID to group name
                    WCHAR name[256], domain[256];
                    DWORD cchName = 256, cchDomain = 256;
                    SID_NAME_USE sidType;

                    if (LookupAccountSidW(
                         NULL,                 // local machine
                         m.lgrmi2_sid,         // SID from NetLocalGroupGetMembers
                         name, &cchName,
                         domain, &cchDomain,
                         &sidType)) {
        
                       std::wstring groupName(name);

                       // Avoid infinite recursion
                       if (std::find(visitedGroups.begin(), visitedGroups.end(), groupName) == visitedGroups.end()) {
                            GetAllUsersInLocalGroup(groupName, users, visitedGroups);
                       }
                    }
              }

            }
            NetApiBufferFree(pBuf);
            pBuf = nullptr;
        }
    } while (nStatus == ERROR_MORE_DATA);
}

extern "C" {

// Validate Windows local credentials using LogonUserW
JNIEXPORT jboolean JNICALL
Java_com_example_UserManagement_UserManager_validateWindowsUser
  (JNIEnv* env, jobject /*obj*/, jstring jusername, jstring jpassword) {

    std::wstring username = jstringToWString(env, jusername);
    std::wstring password = jstringToWString(env, jpassword);

    // Treat as local machine account; domain can be nullptr or L"."
    
    HANDLE hToken = nullptr;                 //Handle -> generic type , a user Token as a proof for successfull login
    BOOL ok = LogonUserW(
        username.c_str(),                     //pointer to username
        nullptr,                              // doamin name --> here local machine
        password.c_str(),                     //pointer to password
        LOGON32_LOGON_INTERACTIVE,            //LOGON type --normal interactive logon using keyboard , screen
        LOGON32_PROVIDER_DEFAULT,             //default windows authentication provider is used
        &hToken                               //store windows token handle
    );
    if (ok && hToken) {                      //hToken -> null means = false , else true              
        CloseHandle(hToken);
        return JNI_TRUE;
    }
    return JNI_FALSE;
}


JNIEXPORT jboolean JNICALL
Java_com_example_UserManagement_UserManager_isWindowsAdmin
(JNIEnv* env, jobject /*obj*/, jstring jusername, jstring jpassword) {

    std::wstring username = jstringToWString(env, jusername);
    std::wstring password = jstringToWString(env, jpassword);

    std::vector<std::wstring> allAdminUsers;
    std::vector<std::wstring> visitedGroups;
    GetAllUsersInLocalGroup(L"Administrators", allAdminUsers, visitedGroups);

    for (const auto& u : allAdminUsers) {
        // u is in "DOMAIN\Username" or "MACHINE\Username" format
        size_t pos = u.find(L"\\");
        std::wstring simpleName = (pos != std::wstring::npos) ? u.substr(pos + 1) : u;

        if (_wcsicmp(simpleName.c_str(), username.c_str()) == 0 ||
            _wcsicmp(u.c_str(), username.c_str()) == 0) {
            return JNI_TRUE;
        }
    }

    return JNI_FALSE;
}
} 
extern "C" {

// Create a local user using NetUserAdd (USER_INFO_1)
JNIEXPORT jboolean JNICALL
Java_com_example_UserManagement_UserManager_createUser
  (JNIEnv* env, jobject /*obj*/, jstring jusername, jstring jpassword) {

    std::wstring username = jstringToWString(env, jusername);
    std::wstring password = jstringToWString(env, jpassword);

    USER_INFO_1 ui{};
    ui.usri1_name        = const_cast<LPWSTR>(username.c_str());
    ui.usri1_password    = const_cast<LPWSTR>(password.c_str());
    ui.usri1_priv        = USER_PRIV_USER;
    ui.usri1_home_dir    = nullptr;
    ui.usri1_comment     = nullptr;
    ui.usri1_flags       = UF_SCRIPT | UF_DONT_EXPIRE_PASSWD; 
    ui.usri1_script_path = nullptr;

    DWORD parm_err = 0;
    NET_API_STATUS n = NetUserAdd(nullptr, 1, reinterpret_cast<LPBYTE>(&ui), &parm_err);
    return (n == NERR_Success) ? JNI_TRUE : JNI_FALSE;
}

// Delete a local user using NetUserDel
JNIEXPORT jboolean JNICALL
Java_com_example_UserManagement_UserManager_deleteUser
  (JNIEnv* env, jobject /*obj*/, jstring jusername) {

    std::wstring username = jstringToWString(env, jusername);
    NET_API_STATUS n = NetUserDel(nullptr, username.c_str());
    return (n == NERR_Success) ? JNI_TRUE : JNI_FALSE;
}

// Update a user's password using NetUserSetInfo level 1003 (USER_INFO_1003)
JNIEXPORT jboolean JNICALL
Java_com_example_UserManagement_UserManager_updateUser
  (JNIEnv* env, jobject /*obj*/, jstring jusername, jstring jnewPassword) {

    std::wstring username    = jstringToWString(env, jusername);
    std::wstring newPassword = jstringToWString(env, jnewPassword);

    USER_INFO_1003 ui{};
    ui.usri1003_password = const_cast<LPWSTR>(newPassword.c_str());

    NET_API_STATUS n = NetUserSetInfo(
        nullptr,                           // local machine
        username.c_str(),
        1003,                             //level
        reinterpret_cast<LPBYTE>(&ui),
        nullptr
    );
    return (n == NERR_Success) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jobject JNICALL Java_com_example_UserManagement_UserManager_listAllUsers
  (JNIEnv *env, jobject obj) {
    LPUSER_INFO_0 pBuf = NULL;
    DWORD dwLevel = 0;
    DWORD dwPrefMaxLen = MAX_PREFERRED_LENGTH;
    DWORD dwEntriesRead = 0;
    DWORD dwTotalEntries = 0;
    NET_API_STATUS nStatus;

    std::vector<std::wstring> userList;

    nStatus = NetUserEnum(NULL, dwLevel, FILTER_NORMAL_ACCOUNT,
                          (LPBYTE*)&pBuf, dwPrefMaxLen,
                          &dwEntriesRead, &dwTotalEntries, NULL);

    if ((nStatus == NERR_Success || nStatus == ERROR_MORE_DATA) && pBuf != NULL) {
        LPUSER_INFO_0 pTmpBuf;
        DWORD i;
        for (i = 0, pTmpBuf = pBuf; i < dwEntriesRead; i++, pTmpBuf++) {
            if (pTmpBuf != NULL) {
                userList.push_back(pTmpBuf->usri0_name);
            }
        }
    }

    if (pBuf != NULL) {
        NetApiBufferFree(pBuf);
    }

    // Convert vector<wstring> -> java.util.ArrayList<String>
    jclass arrayListClass = env->FindClass("java/util/ArrayList");
    jmethodID init = env->GetMethodID(arrayListClass, "<init>", "()V");
    jobject arrayListObj = env->NewObject(arrayListClass, init);

    jmethodID addMethod = env->GetMethodID(arrayListClass, "add", "(Ljava/lang/Object;)Z");

    for (const auto &u : userList) {
        jstring juser = env->NewString((const jchar*)u.c_str(), (jsize)u.size());
        env->CallBooleanMethod(arrayListObj, addMethod, juser);
    }

    return arrayListObj;
}
} 
